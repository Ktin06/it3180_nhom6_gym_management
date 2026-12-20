import { Alert, Button, Empty, Modal, Skeleton } from 'antd'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { auditLogsApi } from '../api/audit-logs-api'
import { formatAuditValue } from '../labels'
import type { AuditValue } from '../types/audit-logs'

// JSON objects can arrive with different key orders while representing the same value.
function comparableValue(value: AuditValue | undefined): string | undefined {
  return JSON.stringify(value, (_key, item: AuditValue) => {
    if (item === null || typeof item !== 'object' || Array.isArray(item)) return item
    return Object.fromEntries(
      Object.keys(item)
        .sort()
        .map((key) => [key, item[key]]),
    )
  })
}

export function AuditLogDetailDialog({ id, onClose }: { id: number; onClose: () => void }) {
  const detail = useRemoteQuery(auditLogsApi.detail, id)
  const before = detail.data?.oldValue ?? {}
  const after = detail.data?.newValue ?? {}
  const fields = Array.from(new Set([...Object.keys(before), ...Object.keys(after)]))

  return (
    <Modal open title={`Chi tiết nhật ký #${id}`} onCancel={onClose} footer={null} width={640}>
      {detail.loading && (
        <div role="status" aria-label="Đang tải chi tiết">
          <Skeleton active />
        </div>
      )}
      {Boolean(detail.error) && (
        <Alert
          type="error"
          showIcon
          title={errorMessage(detail.error)}
          action={
            <Button size="small" onClick={detail.reload}>
              Thử lại
            </Button>
          }
        />
      )}
      {detail.data && (
        <>
          {fields.length === 0 ? (
            <Empty description="Không có giá trị thay đổi." />
          ) : (
            <table className="audit-log-detail-table" aria-label="So sánh giá trị">
              <thead>
                <tr>
                  <th scope="col">Tên trường</th>
                  <th scope="col">Giá trị cũ</th>
                  <th scope="col">Giá trị mới</th>
                </tr>
              </thead>
              <tbody>
                {fields.map((field) => {
                  const oldValue = Object.hasOwn(before, field) ? before[field] : undefined
                  const newValue = Object.hasOwn(after, field) ? after[field] : undefined
                  const changed = comparableValue(oldValue) !== comparableValue(newValue)
                  return (
                    <tr key={field} className={changed ? 'audit-log-changed' : undefined}>
                      <th scope="row">{field}</th>
                      <td>{formatAuditValue(field, oldValue, { ...after, ...before })}</td>
                      <td>{formatAuditValue(field, newValue, { ...before, ...after })}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          )}
          {detail.data.ip && <p className="audit-log-ip">Địa chỉ IP {detail.data.ip}</p>}
        </>
      )}
    </Modal>
  )
}
