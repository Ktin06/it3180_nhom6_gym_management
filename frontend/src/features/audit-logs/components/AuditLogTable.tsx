import { Button, Empty, Pagination } from 'antd'
import type { ReactNode } from 'react'
import type { PageResponse } from '../../../services/list-types'
import { auditActionLabel, auditActorLabel, entityLabels, formatAuditTime } from '../labels'
import type { AuditLogSummary } from '../types/audit-logs'

const columns = [
  'Thời điểm',
  'Người thao tác',
  'Chi nhánh',
  'Hành động',
  'Bảng dữ liệu',
  'Mã bản ghi',
  'Trường đã đổi',
  'Chi tiết',
] as const

export function AuditLogTable({
  data,
  onPageChange,
  onView,
}: {
  data: PageResponse<AuditLogSummary>
  onPageChange: (page: number) => void
  onView: (id: number) => void
}) {
  return (
    <>
      {data.content.length === 0 ? (
        <Empty description="Không có nhật ký phù hợp với bộ lọc." />
      ) : (
        <table role="table" className="audit-log-table" aria-label="Danh sách nhật ký">
          <thead role="rowgroup">
            <tr role="row">
              {columns.map((label) => (
                <th key={label} role="columnheader" scope="col">
                  {label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody role="rowgroup">
            {data.content.map((entry) => {
              const cells: ReactNode[] = [
                <time dateTime={entry.createdAt}>{formatAuditTime(entry.createdAt)}</time>,
                auditActorLabel(entry.actorName, entry.actorRole),
                entry.branchName ?? '—',
                auditActionLabel(entry.action, entry.entity),
                entityLabels.get(entry.entity) ?? entry.entity,
                entry.entityId ?? '—',
                entry.changedFields.join(', ') || '—',
                <Button
                  onClick={() => onView(entry.id)}
                  aria-label={`Xem chi tiết nhật ký ${entry.id}`}
                >
                  Xem
                </Button>,
              ]
              return (
                <tr role="row" key={entry.id}>
                  {columns.map((label, index) => (
                    <td key={label} role="cell">
                      <span className="audit-log-card-label" aria-hidden="true">
                        {label}
                      </span>
                      <span className="audit-log-cell-value">{cells[index]}</span>
                    </td>
                  ))}
                </tr>
              )
            })}
          </tbody>
        </table>
      )}
      {data.totalPages > 1 && (
        <Pagination
          className="audit-log-pagination"
          current={data.page + 1}
          pageSize={data.size}
          total={data.totalElements}
          showSizeChanger={false}
          onChange={(page) => onPageChange(page - 1)}
          showLessItems
        />
      )}
    </>
  )
}
