import {
  EditOutlined,
  HistoryOutlined,
  ImportOutlined,
  PlusOutlined,
  ReloadOutlined,
  SettingOutlined,
  SlidersOutlined,
  StopOutlined,
  CheckCircleOutlined,
} from '@ant-design/icons'
import { Alert, App, Button, Card, Grid, Input, Modal, Select, Space, Table, Tag, Typography } from 'antd'
import { useContext, useEffect, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import '../../../components/feature-pages.css'
import { errorMessage } from '../../../services/api-error'
import type { PageResponse } from '../../../services/list-types'
import { dashboardApi } from '../../dashboard/api/dashboard'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { inventoriesApi } from '../api/inventories-api'
import { productsApi } from '../api/products-api'
import { MinQuantityModal } from '../components/MinQuantityModal'
import { ProductFormModal } from '../components/ProductFormModal'
import { StockAdjustModal } from '../components/StockAdjustModal'
import { StockImportModal } from '../components/StockImportModal'
import { StockMovementDrawer } from '../components/StockMovementDrawer'
import { STOCK_STATUS_META, vndFormat } from '../sales-format'
import type {
  InventoriesGateway,
  InventoryRowDto,
  InventorySummaryDto,
  ProductsGateway,
  ProductStatus,
  StockStatus,
} from '../types/sales'

interface FilterState {
  q: string
  stockStatus: StockStatus[]
  productStatus?: ProductStatus
  page: number
  size: number
  nonce: number
}

interface BranchLoadState {
  nonce: number
  branches?: DashboardBranch[]
  error?: unknown
}

interface InventoryLoadResult {
  key: string
  data?: PageResponse<InventoryRowDto>
  summary?: InventorySummaryDto
  error?: unknown
}

export interface InventoryPageProps {
  products?: ProductsGateway
  inventories?: InventoriesGateway
  loadBranches?: () => Promise<DashboardBranch[]>
  role?: Role
}

const INITIAL_FILTERS: FilterState = {
  q: '',
  stockStatus: [],
  productStatus: undefined,
  page: 0,
  size: 20,
  nonce: 0,
}

function branchLabel(branch: DashboardBranch): string {
  const base = `${branch.name} (${branch.code})`
  return branch.status === 'INACTIVE' ? `${base} – Ngừng hoạt động` : base
}

/**
 * Màn hình quản lý kho và danh mục sản phẩm (F12, M-12a `/kho`).
 * - Chủ chuỗi: chọn chi nhánh (mặc định chi nhánh đang hoạt động đầu tiên), thêm/sửa/ngừng/mở bán sản phẩm và thao tác kho.
 * - Quản lý chi nhánh: xem danh mục và thao tác nhập, điều chỉnh, đặt mức cảnh báo, xem lịch sử chi nhánh mình.
 */
export function InventoryPage({
  products = productsApi,
  inventories = inventoriesApi,
  loadBranches = dashboardApi.branches,
  role: roleProp,
}: InventoryPageProps = {}) {
  const { message } = App.useApp()
  const auth = useContext(AuthContext)
  const screens = Grid.useBreakpoint()
  const pinActionsRight = Boolean(screens.md)
  const role: Role | undefined = roleProp ?? auth?.user?.role
  const isChainOwner = role === 'SUPER_ADMIN'
  const isManager = role === 'BRANCH_MANAGER'
  const canAccess = isChainOwner || isManager

  const [branchesNonce, setBranchesNonce] = useState(0)
  const [branchLoadState, setBranchLoadState] = useState<BranchLoadState>()
  const [selectedBranchId, setSelectedBranchId] = useState<number>()

  const [searchInput, setSearchInput] = useState('')
  const [filters, setFilters] = useState<FilterState>(INITIAL_FILTERS)
  const [loadResult, setLoadResult] = useState<InventoryLoadResult>()

  const [editingProduct, setEditingProduct] = useState<InventoryRowDto | null>()
  const [statusTarget, setStatusTarget] = useState<{
    row: InventoryRowDto
    action: 'deactivate' | 'activate'
  }>()
  const [statusPending, setStatusPending] = useState(false)
  const [importingRow, setImportingRow] = useState<InventoryRowDto>()
  const [adjustingRow, setAdjustingRow] = useState<InventoryRowDto>()
  const [minQtyRow, setMinQtyRow] = useState<InventoryRowDto>()
  const [historyRow, setHistoryRow] = useState<InventoryRowDto>()
  const [actionError, setActionError] = useState<string>()

  useEffect(() => {
    if (!isChainOwner) return
    let active = true
    loadBranches().then(
      (rows) => active && setBranchLoadState({ nonce: branchesNonce, branches: rows }),
      (error: unknown) => active && setBranchLoadState({ nonce: branchesNonce, error }),
    )
    return () => {
      active = false
    }
  }, [branchesNonce, isChainOwner, loadBranches])

  const currentBranches =
    isChainOwner && branchLoadState?.nonce === branchesNonce ? branchLoadState : undefined
  const branches = currentBranches?.branches ?? []
  const defaultBranchId = (branches.find((b) => b.status === 'ACTIVE') ?? branches[0])?.id
  const effectiveBranchId = isChainOwner ? (selectedBranchId ?? defaultBranchId) : undefined
  const loadingBranches = isChainOwner && !currentBranches
  const branchesError = isChainOwner ? currentBranches?.error : undefined

  const waitingForBranch = isChainOwner && effectiveBranchId === undefined
  const stockStatusParam = filters.stockStatus.join(',')
  const reqKey = JSON.stringify({
    branchId: effectiveBranchId ?? null,
    q: filters.q,
    stockStatus: stockStatusParam,
    productStatus: filters.productStatus ?? null,
    page: filters.page,
    size: filters.size,
    nonce: filters.nonce,
  })

  useEffect(() => {
    if (!canAccess || waitingForBranch) return
    let active = true
    const stockFilter = stockStatusParam ? (stockStatusParam.split(',') as StockStatus[]) : undefined

    Promise.all([
      inventories.list({
        branchId: effectiveBranchId,
        q: filters.q || undefined,
        stockStatus: stockFilter,
        productStatus: filters.productStatus,
        page: filters.page,
        size: filters.size,
      }),
      inventories.summary(effectiveBranchId),
    ]).then(
      ([data, summary]) => active && setLoadResult({ key: reqKey, data, summary }),
      (error: unknown) => active && setLoadResult({ key: reqKey, error }),
    )

    return () => {
      active = false
    }
  }, [
    canAccess,
    effectiveBranchId,
    filters.nonce,
    filters.page,
    filters.productStatus,
    filters.q,
    filters.size,
    inventories,
    reqKey,
    stockStatusParam,
    waitingForBranch,
  ])

  if (!canAccess) {
    return (
      <section className="feature-page" aria-labelledby="inventory-denied-heading">
        <h2 id="inventory-denied-heading">Quản lý kho</h2>
        <Alert
          type="error"
          showIcon
          title="Bạn không có quyền truy cập trang kho."
          description="Chỉ quản lý chi nhánh và chủ chuỗi mới được truy cập màn hình kho."
        />
      </section>
    )
  }

  const currentResult = loadResult?.key === reqKey ? loadResult : undefined
  const loading = !waitingForBranch && !currentResult
  const loadError = waitingForBranch ? undefined : currentResult?.error
  const tableData = currentResult?.data ?? loadResult?.data
  const summary = currentResult?.summary ?? loadResult?.summary
  const actionBranchId = isChainOwner ? (effectiveBranchId ?? null) : null

  function reloadAll() {
    setFilters((prev) => ({ ...prev, nonce: prev.nonce + 1 }))
  }

  function applySearch() {
    setFilters((prev) => ({ ...prev, q: searchInput.trim(), page: 0 }))
  }

  async function confirmStatusChange(target: {
    row: InventoryRowDto
    action: 'deactivate' | 'activate'
  }) {
    setStatusPending(true)
    setActionError(undefined)
    try {
      if (target.action === 'deactivate') {
        await products.deactivate(target.row.productId)
        void message?.success?.(`Đã ngừng bán ${target.row.sku}.`)
      } else {
        await products.activate(target.row.productId)
        void message?.success?.(`Đã mở bán lại ${target.row.sku}.`)
      }
      setStatusTarget(undefined)
      reloadAll()
    } catch (cause) {
      setStatusTarget(undefined)
      setActionError(errorMessage(cause))
    } finally {
      setStatusPending(false)
    }
  }

  return (
    <section className="feature-page" aria-labelledby="inventory-heading">
      <div className="feature-heading">
        <div>
          <h2 id="inventory-heading">Quản lý kho và sản phẩm</h2>
          <p>Theo dõi tồn kho theo chi nhánh, cảnh báo sắp hết, nhập hàng và lịch sử kho.</p>
        </div>
        {isChainOwner && (
          <Button
            type="primary"
            icon={<PlusOutlined />}
            style={{ minHeight: 40 }}
            onClick={() => {
              setActionError(undefined)
              setEditingProduct(null)
            }}
          >
            Thêm sản phẩm
          </Button>
        )}
      </div>

      {import.meta.env.DEV && import.meta.env.VITE_F12_MOCK === 'true' && (
        <Alert
          type="warning"
          showIcon
          title="Dữ liệu minh họa"
          description="Đang chạy chế độ dữ liệu giả (VITE_F12_MOCK=true)."
          style={{ marginBottom: 16 }}
        />
      )}

      <Card size="small" style={{ marginBottom: 16 }}>
        <Space wrap size={16} align="center" style={{ justifyContent: 'space-between', width: '100%' }}>
          <div>
            <Typography.Text strong style={{ fontSize: 16 }}>
              Cần nhập: {summary?.needRestockCount ?? 0}
            </Typography.Text>
            <Typography.Text type="secondary" style={{ marginLeft: 12 }}>
              (Sắp hết: {summary?.lowCount ?? 0} · Hết hàng: {summary?.outCount ?? 0})
            </Typography.Text>
          </div>
          <Button
            size="small"
            onClick={() =>
              setFilters((prev) => ({
                ...prev,
                stockStatus: ['LOW', 'OUT'],
                productStatus: 'ACTIVE',
                page: 0,
              }))
            }
          >
            Lọc hàng cần nhập
          </Button>
        </Space>
      </Card>

      <div className="feature-content">
        <div className="feature-filters">
          {isChainOwner && (
            <div className="feature-filter">
              <label htmlFor="inventory-branch">Chi nhánh</label>
              <Select<number>
                id="inventory-branch"
                loading={loadingBranches}
                value={effectiveBranchId}
                placeholder="Chọn chi nhánh"
                options={branches.map((branch) => ({
                  value: branch.id,
                  label: branchLabel(branch),
                }))}
                onChange={(branchId) => {
                  setSelectedBranchId(branchId)
                  setFilters((prev) => ({ ...prev, page: 0 }))
                }}
              />
            </div>
          )}

          <div className="feature-filter feature-search">
            <label htmlFor="inventory-search">Tìm sản phẩm</label>
            <Space.Compact style={{ width: '100%' }}>
              <Input
                id="inventory-search"
                value={searchInput}
                placeholder="Tìm theo mã hàng hoặc tên sản phẩm"
                allowClear
                onChange={(e) => {
                  const next = e.target.value
                  setSearchInput(next)
                  if (!next && filters.q) {
                    setFilters((prev) => ({ ...prev, q: '', page: 0 }))
                  }
                }}
                onPressEnter={applySearch}
              />
              <Button onClick={applySearch}>Tìm kiếm</Button>
            </Space.Compact>
          </div>

          <div className="feature-filter">
            <label htmlFor="inventory-stock-status">Tình trạng tồn</label>
            <Select<StockStatus[]>
              id="inventory-stock-status"
              mode="multiple"
              allowClear
              placeholder="Tất cả tình trạng"
              value={filters.stockStatus}
              options={[
                { value: 'OUT', label: 'Hết hàng' },
                { value: 'LOW', label: 'Sắp hết' },
                { value: 'OK', label: 'Còn hàng' },
              ]}
              onChange={(stockStatus) =>
                setFilters((prev) => ({ ...prev, stockStatus, page: 0 }))
              }
            />
          </div>

          <div className="feature-filter">
            <label htmlFor="inventory-product-status">Trạng thái bán</label>
            <Select<ProductStatus | 'ALL'>
              id="inventory-product-status"
              value={filters.productStatus ?? 'ALL'}
              options={[
                { value: 'ALL', label: 'Tất cả' },
                { value: 'ACTIVE', label: 'Đang bán' },
                { value: 'INACTIVE', label: 'Ngừng bán' },
              ]}
              onChange={(value) =>
                setFilters((prev) => ({
                  ...prev,
                  productStatus: value === 'ALL' ? undefined : value,
                  page: 0,
                }))
              }
            />
          </div>

          <Button icon={<ReloadOutlined />} onClick={reloadAll}>
            Tải lại
          </Button>
        </div>

        {Boolean(branchesError) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(branchesError)}
            action={
              <Button size="small" onClick={() => setBranchesNonce((n) => n + 1)}>
                Thử lại
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

        {Boolean(loadError) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(loadError)}
            action={
              <Button size="small" onClick={reloadAll}>
                Thử lại
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

        {actionError && (
          <Alert
            type="error"
            showIcon
            title={actionError}
            action={
              <Button size="small" onClick={() => setActionError(undefined)}>
                Đóng
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

        <div aria-busy={loading}>
          <Table
            rowKey="productId"
            loading={loading}
            dataSource={tableData?.content ?? []}
            scroll={{
              x: pinActionsRight ? (isChainOwner ? 1280 : 1080) : 1030,
            }}
            locale={{
              emptyText: loading
                ? 'Đang tải tồn kho…'
                : loadError
                  ? 'Chưa tải được dữ liệu tồn kho.'
                  : 'Không có sản phẩm phù hợp.',
            }}
            columns={[
              {
                title: 'Mã hàng',
                dataIndex: 'sku',
                width: pinActionsRight ? 145 : 104,
                fixed: pinActionsRight ? undefined : 'left',
              },
              {
                title: 'Sản phẩm',
                dataIndex: 'name',
                width: 220,
                render: (name: string, row: InventoryRowDto) => (
                  <Space size={6} wrap>
                    <span>{name}</span>
                    {row.productStatus === 'INACTIVE' && <Tag color="default">Ngừng bán</Tag>}
                  </Space>
                ),
              },
              {
                title: 'Đơn vị',
                dataIndex: 'unit',
                width: 90,
                render: (unit: string | null) => unit ?? '—',
              },
              {
                title: 'Giá bán',
                dataIndex: 'price',
                width: 130,
                render: (price: number) => vndFormat.format(price),
              },
              {
                title: 'Tồn kho',
                dataIndex: 'quantity',
                width: 95,
              },
              {
                title: 'Mức cảnh báo',
                dataIndex: 'minQuantity',
                width: 120,
              },
              {
                title: 'Tình trạng',
                dataIndex: 'stockStatus',
                width: 120,
                render: (status: StockStatus) => {
                  const meta = STOCK_STATUS_META[status]
                  return <Tag color={meta.color}>{meta.label}</Tag>
                },
              },
              {
                title: 'Thao tác',
                key: 'actions',
                width: pinActionsRight ? (isChainOwner ? 430 : 320) : 186,
                fixed: pinActionsRight ? 'right' : undefined,
                render: (_: unknown, row: InventoryRowDto) => (
                  <Space size={0} wrap>
                    <Button
                      type="link"
                      size="small"
                      icon={<ImportOutlined />}
                      aria-label={`Nhập hàng ${row.sku}`}
                      disabled={row.productStatus === 'INACTIVE' || waitingForBranch}
                      onClick={() => setImportingRow(row)}
                    >
                      Nhập hàng
                    </Button>
                    <Button
                      type="link"
                      size="small"
                      icon={<SlidersOutlined />}
                      aria-label={`Điều chỉnh ${row.sku}`}
                      disabled={waitingForBranch}
                      onClick={() => setAdjustingRow(row)}
                    >
                      Điều chỉnh
                    </Button>
                    <Button
                      type="link"
                      size="small"
                      icon={<SettingOutlined />}
                      aria-label={`Mức cảnh báo ${row.sku}`}
                      disabled={waitingForBranch}
                      onClick={() => setMinQtyRow(row)}
                    >
                      Mức cảnh báo
                    </Button>
                    <Button
                      type="link"
                      size="small"
                      icon={<HistoryOutlined />}
                      aria-label={`Lịch sử ${row.sku}`}
                      disabled={waitingForBranch}
                      onClick={() => setHistoryRow(row)}
                    >
                      Lịch sử
                    </Button>
                    {isChainOwner && (
                      <>
                        <Button
                          type="link"
                          size="small"
                          icon={<EditOutlined />}
                          aria-label={`Sửa ${row.sku}`}
                          onClick={() => setEditingProduct(row)}
                        >
                          Sửa
                        </Button>
                        {row.productStatus === 'ACTIVE' ? (
                          <Button
                            type="link"
                            size="small"
                            danger
                            icon={<StopOutlined />}
                            aria-label={`Ngừng bán ${row.sku}`}
                            onClick={() => setStatusTarget({ row, action: 'deactivate' })}
                          >
                            Ngừng bán
                          </Button>
                        ) : (
                          <Button
                            type="link"
                            size="small"
                            icon={<CheckCircleOutlined />}
                            aria-label={`Mở bán ${row.sku}`}
                            onClick={() => setStatusTarget({ row, action: 'activate' })}
                          >
                            Mở bán
                          </Button>
                        )}
                      </>
                    )}
                  </Space>
                ),
              },
            ]}
            pagination={{
              current: filters.page + 1,
              pageSize: filters.size,
              total: tableData?.totalElements ?? 0,
              showSizeChanger: true,
              pageSizeOptions: [10, 20, 50],
              showTotal: (total) => `${total} sản phẩm`,
              onChange: (page, size) =>
                setFilters((prev) => ({
                  ...prev,
                  page: size !== prev.size ? 0 : page - 1,
                  size,
                })),
            }}
          />
        </div>
      </div>

      {editingProduct !== undefined && (
        <ProductFormModal
          key={editingProduct?.productId ?? 'new'}
          product={editingProduct}
          products={products}
          onClose={() => setEditingProduct(undefined)}
          onSaved={() => {
            const wasEdit = Boolean(editingProduct)
            setEditingProduct(undefined)
            if (wasEdit) {
              reloadAll()
            } else {
              setFilters((prev) => ({
                ...prev,
                productStatus: prev.productStatus === 'INACTIVE' ? undefined : prev.productStatus,
                page: 0,
                nonce: prev.nonce + 1,
              }))
            }
            void message?.success?.(wasEdit ? 'Đã cập nhật sản phẩm.' : 'Đã thêm sản phẩm mới.')
          }}
        />
      )}

      {statusTarget && (
        <Modal
          open
          title={
            statusTarget.action === 'deactivate'
              ? `Ngừng bán ${statusTarget.row.name}?`
              : `Mở bán lại ${statusTarget.row.name}?`
          }
          onCancel={statusPending ? undefined : () => setStatusTarget(undefined)}
          closable={!statusPending}
          mask={{ closable: !statusPending }}
          footer={
            <div className="feature-form-actions" style={{ marginTop: 0 }}>
              <Button disabled={statusPending} onClick={() => setStatusTarget(undefined)}>
                Hủy
              </Button>
              <Button
                type="primary"
                danger={statusTarget.action === 'deactivate'}
                loading={statusPending}
                onClick={() => void confirmStatusChange(statusTarget)}
              >
                {statusTarget.action === 'deactivate' ? 'Xác nhận ngừng bán' : 'Xác nhận mở bán'}
              </Button>
            </div>
          }
        >
          <p style={{ margin: 0 }}>
            {statusTarget.action === 'deactivate'
              ? `Sản phẩm ${statusTarget.row.sku} sẽ không còn hiện trên màn bán hàng tại quầy, nhưng vẫn giữ tồn kho để điều chỉnh khi cần.`
              : `Sản phẩm ${statusTarget.row.sku} sẽ được mở bán trở lại tại quầy.`}
          </p>
        </Modal>
      )}

      {importingRow && (
        <StockImportModal
          key={`import-${importingRow.productId}`}
          row={importingRow}
          branchId={actionBranchId}
          inventories={inventories}
          onClose={() => setImportingRow(undefined)}
          onSaved={() => {
            setImportingRow(undefined)
            reloadAll()
            void message?.success?.('Đã ghi nhận nhập hàng.')
          }}
        />
      )}

      {adjustingRow && (
        <StockAdjustModal
          key={`adjust-${adjustingRow.productId}`}
          row={adjustingRow}
          branchId={actionBranchId}
          inventories={inventories}
          onClose={() => setAdjustingRow(undefined)}
          onSaved={() => {
            setAdjustingRow(undefined)
            reloadAll()
            void message?.success?.('Đã cập nhật điều chỉnh kho.')
          }}
        />
      )}

      {minQtyRow && (
        <MinQuantityModal
          key={`min-${minQtyRow.productId}`}
          row={minQtyRow}
          branchId={actionBranchId}
          inventories={inventories}
          onClose={() => setMinQtyRow(undefined)}
          onSaved={() => {
            setMinQtyRow(undefined)
            reloadAll()
            void message?.success?.('Đã cập nhật mức cảnh báo.')
          }}
        />
      )}

      {historyRow && (
        <StockMovementDrawer
          key={`history-${historyRow.productId}`}
          row={historyRow}
          branchId={effectiveBranchId}
          inventories={inventories}
          onClose={() => setHistoryRow(undefined)}
        />
      )}
    </section>
  )
}
