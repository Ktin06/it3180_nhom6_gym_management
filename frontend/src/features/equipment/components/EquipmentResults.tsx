import { Alert, Button, Empty, Pagination, Skeleton } from 'antd'
import { useEffect, type ReactNode } from 'react'
import { errorMessage } from '../../../services/api-error'
import type { PageResponse } from '../../../services/list-types'

export interface EquipmentColumn<T> {
  label: string
  render: (item: T) => ReactNode
}

export function EquipmentResults<T extends { id: number }>({
  label,
  emptyMessage,
  columns,
  query,
  onPage,
}: {
  label: string
  emptyMessage: string
  columns: EquipmentColumn<T>[]
  query: { loading: boolean; error: unknown; data?: PageResponse<T>; reload: () => void }
  onPage: (page: number) => void
}) {
  const data = query.data
  const fallbackPage =
    data && data.totalPages > 0 && data.page >= data.totalPages ? data.totalPages - 1 : undefined

  useEffect(() => {
    if (fallbackPage !== undefined) onPage(fallbackPage)
  }, [fallbackPage, onPage])

  if (query.loading || fallbackPage !== undefined)
    return (
      <div role="status" aria-label={`Đang tải ${label.toLowerCase()}`}>
        <Skeleton active />
      </div>
    )
  if (query.error !== undefined)
    return (
      <Alert
        type="error"
        showIcon
        title={errorMessage(query.error)}
        action={<Button onClick={query.reload}>Thử lại</Button>}
      />
    )
  if (!data) return null
  const { content, page, size, totalElements, totalPages } = data

  return (
    <>
      {content.length === 0 ? (
        <Empty description={emptyMessage} />
      ) : (
        <table className="equipment-table" role="table" aria-label={label}>
          <thead role="rowgroup">
            <tr role="row">
              {columns.map(({ label }) => (
                <th key={label} role="columnheader" scope="col">
                  {label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody role="rowgroup">
            {content.map((item) => (
              <tr key={item.id} role="row">
                {columns.map(({ label, render }) => (
                  <td role="cell" key={label}>
                    <span className="equipment-card-label" aria-hidden="true">
                      {label}
                    </span>
                    <div>{render(item)}</div>
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {totalPages > 1 && (
        <Pagination
          className="equipment-pagination"
          current={page + 1}
          pageSize={size}
          total={totalElements}
          onChange={(next) => onPage(next - 1)}
          showSizeChanger={false}
          showLessItems
        />
      )}
    </>
  )
}
