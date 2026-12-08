import { Button, Tag } from 'antd'
import type { ReactNode } from 'react'
import { vndFormat } from '../../invoices/invoice-format'
import { displayPromotionTime, promotionStatuses } from '../promotion-format'
import type { Promotion } from '../types/promotion'

const columns = [
  'Mã giảm giá',
  'Loại và mức giảm',
  'Thời gian',
  'Lượt sử dụng',
  'Tình trạng',
  'Chi nhánh',
  'Thao tác',
]

function PromotionCell({ label, children }: { label: string; children: ReactNode }) {
  return (
    <td role="cell">
      <span className="promotions-cell-label" aria-hidden="true">
        {label}
      </span>
      <div>{children}</div>
    </td>
  )
}

export function PromotionTable({
  rows,
  owner,
  disabled,
  onEdit,
  onToggle,
}: {
  rows: Promotion[]
  owner: boolean
  disabled: boolean
  onEdit: (row: Promotion) => void
  onToggle: (row: Promotion) => void
}) {
  return (
    <table className="promotions-table" role="table" aria-label="Danh sách mã giảm giá">
      <thead role="rowgroup">
        <tr role="row">
          {columns.map((column) => (
            <th key={column} scope="col" role="columnheader">
              {column}
            </th>
          ))}
        </tr>
      </thead>
      <tbody role="rowgroup">
        {rows.map((row) => {
          const status = promotionStatuses[row.displayStatus]
          const percentage = row.type === 'PERCENT'
          return (
            <tr key={row.id} role="row">
              <th scope="row" role="rowheader">
                {row.code}
              </th>
              <PromotionCell label={columns[1]}>
                <strong>{percentage ? `${row.value}%` : vndFormat.format(row.value)}</strong>
                <small>{percentage ? 'Phần trăm' : 'Số tiền cố định'}</small>
                {row.maxDiscount != null && (
                  <small>Tối đa {vndFormat.format(row.maxDiscount)}</small>
                )}
                {row.minAmount != null && (
                  <small>Đơn tối thiểu {vndFormat.format(row.minAmount)}</small>
                )}
              </PromotionCell>
              <PromotionCell label={columns[2]}>
                <time dateTime={row.startAt}>{displayPromotionTime(row.startAt)}</time>
                <time dateTime={row.endAt}>{displayPromotionTime(row.endAt)}</time>
              </PromotionCell>
              <PromotionCell label={columns[3]}>
                <span>
                  {row.usedCount} / {row.usageLimit ?? 'Không giới hạn'}
                </span>
                {row.remainingUses != null && <small>Còn {row.remainingUses} lượt</small>}
              </PromotionCell>
              <PromotionCell label={columns[4]}>
                <Tag color={status.color}>{status.label}</Tag>
              </PromotionCell>
              <PromotionCell label={columns[5]}>
                {row.branchId == null
                  ? 'Toàn chuỗi'
                  : row.branchName || `Chi nhánh ${row.branchId}`}
              </PromotionCell>
              <PromotionCell label={columns[6]}>
                {owner || row.branchId != null ? (
                  <div className="promotions-row-actions">
                    <Button size="small" onClick={() => onEdit(row)} disabled={disabled}>
                      Sửa
                    </Button>
                    <Button
                      size="small"
                      danger={row.status === 'ACTIVE'}
                      onClick={() => onToggle(row)}
                      disabled={disabled}
                    >
                      {row.status === 'ACTIVE' ? 'Ngừng' : 'Mở lại'}
                    </Button>
                  </div>
                ) : (
                  <span>Chỉ xem</span>
                )}
              </PromotionCell>
            </tr>
          )
        })}
      </tbody>
    </table>
  )
}
