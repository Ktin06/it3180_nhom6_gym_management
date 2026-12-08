import { Alert, Button, Card, Empty, Input, Modal, Pagination, Skeleton } from 'antd'
import { isAxiosError } from 'axios'
import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { dashboardApi } from '../../dashboard/api/dashboard'
import { promotionsApi } from '../api/promotions-api'
import { PromotionForm } from '../components/PromotionForm'
import { PromotionTable } from '../components/PromotionTable'
import { promotionStatuses } from '../promotion-format'
import type { Promotion, PromotionDisplayStatus, PromotionQuery } from '../types/promotion'
import '../promotions.css'

const pageSize = 20
const firstPage: PromotionQuery = { page: 0, size: pageSize }
type Dialog =
  { kind: 'create' } | { kind: 'edit'; row: Promotion } | { kind: 'toggle'; row: Promotion }

async function loadBranches(owner: boolean) {
  return owner ? dashboardApi.branches() : []
}

async function loadPromotion(id: number | undefined) {
  return id === undefined ? undefined : promotionsApi.detail(id)
}

export function PromotionsPage() {
  const role = useAuth().user?.role
  if (role !== 'SUPER_ADMIN' && role !== 'BRANCH_MANAGER') {
    return <Alert type="error" title="Bạn không có quyền xem mã khuyến mãi." showIcon />
  }
  return <PromotionManagement key={role} owner={role === 'SUPER_ADMIN'} />
}

function PromotionManagement({ owner }: { owner: boolean }) {
  const list = useRemoteQuery(promotionsApi.list, firstPage)
  const branches = useRemoteQuery(loadBranches, owner)
  const detail = useRemoteQuery<number | undefined, Promotion | undefined>(loadPromotion, undefined)
  const [dialog, setDialog] = useState<Dialog>()
  const [notice, setNotice] = useState<string>()
  const [writeError, setWriteError] = useState<{ text: string; conflict: boolean }>()
  const [saving, setSaving] = useState(false)
  const inFlight = useRef(false)
  const isEdit = dialog?.kind === 'edit'
  const isToggle = dialog?.kind === 'toggle'
  const deactivating = isToggle && dialog.row.status === 'ACTIVE'
  const verb = deactivating ? 'Ngừng' : 'Mở lại'
  const title = isEdit
    ? `Sửa mã ${dialog.row.code}`
    : isToggle
      ? `${verb} mã ${dialog.row.code}`
      : 'Tạo mã giảm giá'

  useEffect(() => {
    if (!list.data) return
    const lastPage = Math.max(0, list.data.totalPages - 1)
    if (list.query.page > lastPage) list.changeQuery({ ...list.query, page: lastPage })
  }, [list])

  function open(next: Dialog) {
    setWriteError(undefined)
    setDialog(next)
    if (next.kind === 'edit') detail.changeQuery(next.row.id)
  }

  function close() {
    if (!inFlight.current) setDialog(undefined)
  }

  function refreshDetail() {
    setWriteError(undefined)
    detail.reload()
  }

  async function write(action: () => Promise<Promotion>, success: (row: Promotion) => string) {
    if (inFlight.current) return
    inFlight.current = true
    setSaving(true)
    setNotice(undefined)
    setWriteError(undefined)
    try {
      const row = await action()
      setNotice(success(row))
      setDialog(undefined)
      list.reload()
    } catch (cause) {
      const conflict = isEdit && isAxiosError(cause) && cause.response?.status === 409
      setWriteError({ text: errorMessage(cause), conflict })
    } finally {
      inFlight.current = false
      setSaving(false)
    }
  }

  return (
    <section className="promotions-page" aria-labelledby="promotions-heading">
      <header className="promotions-header">
        <h2 id="promotions-heading">Khuyến mãi</h2>
        <Button type="primary" onClick={() => open({ kind: 'create' })}>
          Tạo mã
        </Button>
      </header>
      {notice && <Alert type="success" title={notice} showIcon />}
      <Card className="promotions-card">
        <form
          className="promotions-filters"
          onSubmit={(event) => {
            event.preventDefault()
            const data = new FormData(event.currentTarget)
            list.changeQuery({
              ...firstPage,
              q: String(data.get('q') ?? '').trim() || undefined,
              status: (data.get('status') || undefined) as PromotionDisplayStatus | undefined,
              branchId: owner ? Number(data.get('branchId')) || undefined : undefined,
            })
          }}
        >
          <label>
            Tìm theo mã
            <Input name="q" placeholder="Ví dụ HE2026" />
          </label>
          <label>
            Tình trạng
            <select name="status" aria-label="Tình trạng">
              <option value="">Tất cả tình trạng</option>
              {Object.entries(promotionStatuses).map(([value, meta]) => (
                <option key={value} value={value}>
                  {meta.label}
                </option>
              ))}
            </select>
          </label>
          {owner && (
            <label>
              Lọc chi nhánh
              <select name="branchId" aria-label="Lọc chi nhánh">
                <option value="">Tất cả chi nhánh</option>
                {branches.data?.map((branch) => (
                  <option key={branch.id} value={branch.id}>
                    {branch.name} ({branch.code})
                  </option>
                ))}
              </select>
            </label>
          )}
          <div className="promotions-row-actions">
            <Button type="primary" htmlType="submit">
              Lọc
            </Button>
            <Button onClick={list.reload}>Tải lại</Button>
          </div>
        </form>
        {owner && Boolean(branches.error) && (
          <Alert
            type="warning"
            title={errorMessage(branches.error)}
            action={<Button onClick={branches.reload}>Tải lại chi nhánh</Button>}
          />
        )}
        {list.loading && <Skeleton active />}
        {Boolean(list.error) && (
          <Alert
            type="error"
            title={errorMessage(list.error)}
            action={<Button onClick={list.reload}>Thử lại</Button>}
            showIcon
          />
        )}
        {list.data &&
          (list.data.content.length ? (
            <PromotionTable
              rows={list.data.content}
              owner={owner}
              disabled={Boolean(dialog)}
              onEdit={(row) => open({ kind: 'edit', row })}
              onToggle={(row) => open({ kind: 'toggle', row })}
            />
          ) : (
            <Empty description="Không có mã khuyến mãi phù hợp." />
          ))}
        {list.data && list.data.totalPages > 1 && (
          <Pagination
            current={list.query.page + 1}
            pageSize={pageSize}
            total={list.data.totalElements}
            showSizeChanger={false}
            size="small"
            onChange={(page) => list.changeQuery({ ...list.query, page: page - 1 })}
          />
        )}
      </Card>
      <Modal
        open={Boolean(dialog)}
        title={title}
        onCancel={close}
        closable={!saving}
        keyboard={!saving}
        mask={{ closable: !saving }}
        destroyOnHidden
        footer={null}
      >
        <div className="promotions-editor">
          {writeError && (
            <Alert
              type="error"
              title={writeError.text}
              action={writeError.conflict && <Button onClick={refreshDetail}>Tải lại mã</Button>}
              showIcon
            />
          )}
          {dialog?.kind === 'create' && (
            <PromotionForm
              mode="create"
              branches={owner ? (branches.data ?? []) : undefined}
              saving={saving}
              onCancel={close}
              onSave={(input) =>
                write(
                  () => promotionsApi.create(input),
                  (row) => `Đã tạo mã ${row.code}.`,
                )
              }
            />
          )}
          {isEdit && detail.loading && <Skeleton active />}
          {isEdit && Boolean(detail.error) && (
            <Alert
              type="error"
              title={errorMessage(detail.error)}
              action={<Button onClick={refreshDetail}>Tải lại mã</Button>}
              showIcon
            />
          )}
          {isEdit && detail.data && (
            <PromotionForm
              mode="edit"
              promotion={detail.data}
              conflict={Boolean(writeError?.conflict)}
              saving={saving}
              onCancel={close}
              onSave={(input) =>
                write(
                  () => promotionsApi.update(dialog.row.id, input),
                  (row) => `Đã lưu mã ${row.code}.`,
                )
              }
            />
          )}
          {isToggle && (
            <>
              <p>
                {deactivating
                  ? 'Mã sẽ dừng áp dụng cho các lượt dùng mới.'
                  : 'Mã sẽ được mở lại theo thời gian và số lượt còn hiệu lực.'}
              </p>
              <div className="promotions-actions">
                <Button onClick={close} disabled={saving}>
                  Hủy
                </Button>
                <Button
                  type="primary"
                  danger={deactivating}
                  loading={saving}
                  onClick={() => {
                    const action = deactivating ? promotionsApi.deactivate : promotionsApi.activate
                    void write(
                      () => action(dialog.row.id),
                      (row) => `Đã ${verb.toLowerCase()} mã ${row.code}.`,
                    )
                  }}
                >
                  Xác nhận
                </Button>
              </div>
            </>
          )}
        </div>
      </Modal>
    </section>
  )
}
