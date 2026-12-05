import { Alert, Button, Drawer, Input, Select, Table, Tag, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import {
  formatSignedQuantity,
  formatVnDateTime,
  MOVEMENT_TYPE_META,
  vndFormat,
} from '../sales-format'
import type {
  InventoriesGateway,
  InventoryRowDto,
  StockMovementDto,
  StockMovementQuery,
  StockMovementType,
} from '../types/sales'

/** Ngăn kéo lịch sử kho của một sản phẩm theo chi nhánh (UC-F12.4, BR-F12-08). */
export function StockMovementDrawer({
  row,
  branchId,
  inventories,
  onClose,
}: {
  row: InventoryRowDto
  branchId?: number
  inventories: InventoriesGateway
  onClose: () => void
}) {
  const [fromDateInput, setFromDateInput] = useState('')
  const [toDateInput, setToDateInput] = useState('')
  const [dateError, setDateError] = useState<string>()

  const initialQuery: StockMovementQuery = {
    branchId,
    productId: row.productId,
    page: 0,
    size: 20,
  }
  const history = useRemoteQuery(inventories.movements, initialQuery)

  function applyDateFilter(nextFrom: string, nextTo: string) {
    if (nextFrom && nextTo && nextFrom > nextTo) {
      setDateError('Từ ngày không được sau đến ngày.')
      return
    }
    setDateError(undefined)
    history.changeQuery({
      ...history.query,
      fromDate: nextFrom || undefined,
      toDate: nextTo || undefined,
      page: 0,
    })
  }

  return (
    <Drawer
      open
      title={`Lịch sử kho – ${row.name} (${row.sku})`}
      size="large"
      onClose={onClose}
    >
      <div className="feature-filters">
        <div className="feature-filter">
          <label htmlFor="movement-type-filter">Loại thao tác</label>
          <Select<StockMovementType | 'ALL'>
            id="movement-type-filter"
            value={history.query.type ?? 'ALL'}
            options={[
              { value: 'ALL', label: 'Tất cả' },
              { value: 'IN', label: 'Nhập' },
              { value: 'OUT', label: 'Xuất bán' },
              { value: 'ADJUST', label: 'Điều chỉnh' },
            ]}
            onChange={(value) =>
              history.changeQuery({
                ...history.query,
                type: value === 'ALL' ? undefined : value,
                page: 0,
              })
            }
          />
        </div>
        <div className="feature-filter">
          <label htmlFor="movement-from-date">Từ ngày</label>
          <Input
            id="movement-from-date"
            type="date"
            value={fromDateInput}
            onChange={(e) => {
              const nextFrom = e.target.value
              setFromDateInput(nextFrom)
              applyDateFilter(nextFrom, toDateInput)
            }}
          />
        </div>
        <div className="feature-filter">
          <label htmlFor="movement-to-date">Đến ngày</label>
          <Input
            id="movement-to-date"
            type="date"
            value={toDateInput}
            onChange={(e) => {
              const nextTo = e.target.value
              setToDateInput(nextTo)
              applyDateFilter(fromDateInput, nextTo)
            }}
          />
        </div>
        <Button onClick={history.reload}>Tải lại</Button>
      </div>

      {dateError && <Alert type="warning" showIcon title={dateError} style={{ marginBottom: 16 }} />}
      {Boolean(history.error) && (
        <Alert
          type="error"
          showIcon
          title={errorMessage(history.error)}
          action={
            <Button size="small" onClick={history.reload}>
              Thử lại
            </Button>
          }
          style={{ marginBottom: 16 }}
        />
      )}

      <Table
        rowKey="id"
        loading={history.loading}
        dataSource={history.data?.content ?? []}
        scroll={{ x: 640 }}
        locale={{
          emptyText: history.loading
            ? 'Đang tải lịch sử kho…'
            : history.error
              ? 'Chưa tải được lịch sử.'
              : 'Chưa có biến động kho nào.',
        }}
        columns={[
          {
            title: 'Thời điểm',
            dataIndex: 'createdAt',
            width: 145,
            render: (createdAt: string) => formatVnDateTime(createdAt),
          },
          {
            title: 'Loại',
            dataIndex: 'type',
            width: 110,
            render: (type: StockMovementType) => {
              const meta = MOVEMENT_TYPE_META[type]
              return <Tag color={meta.color}>{meta.label}</Tag>
            },
          },
          {
            title: 'Số lượng',
            dataIndex: 'signedQuantity',
            width: 95,
            render: (signed: number) => (
              <Typography.Text strong type={signed > 0 ? 'success' : 'danger'}>
                {formatSignedQuantity(signed)}
              </Typography.Text>
            ),
          },
          {
            title: 'Giá nhập / Hóa đơn',
            key: 'detail',
            width: 150,
            render: (_: unknown, item: StockMovementDto) => {
              if (item.invoiceCode) return <span>{item.invoiceCode}</span>
              if (item.unitCost !== null) return <span>Giá nhập: {vndFormat.format(item.unitCost)}</span>
              return <span>—</span>
            },
          },
          {
            title: 'Lý do / Ghi chú',
            dataIndex: 'note',
            width: 180,
            render: (note: string | null) => note ?? '—',
          },
          {
            title: 'Người thao tác',
            dataIndex: 'createdByName',
            width: 150,
          },
        ]}
        pagination={{
          current: history.query.page + 1,
          pageSize: history.query.size,
          total: history.data?.totalElements ?? 0,
          showSizeChanger: true,
          pageSizeOptions: [10, 20, 50],
          onChange: (page, size) =>
            history.changeQuery({
              ...history.query,
              page: size !== history.query.size ? 0 : page - 1,
              size,
            }),
        }}
      />
    </Drawer>
  )
}
