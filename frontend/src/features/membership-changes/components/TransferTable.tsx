import { Card, Tag } from 'antd'
import { Link } from 'react-router-dom'
import { formatVnDate } from '../../trainer/trainer-time'
import type { TransferRequest } from '../types/membership-changes'
const labels = { PENDING: 'Chờ thu phí', COMPLETED: 'Đã hoàn tất', CANCELLED: 'Đã hủy' }
export function TransferTable({ rows, counter }: { rows: TransferRequest[]; counter: boolean }) {
  return (
    <div className="membership-change-grid">
      {rows.map((row) => (
        <Card key={row.id} size="small" title={row.packageName}>
          <p>
            {row.fromMemberName} → {row.toMemberName}
          </p>
          <Tag>{labels[row.status]}</Tag>
          <p>Phí {row.fee.toLocaleString('vi-VN')} đ</p>
          <p>
            Hết hạn {formatVnDate(row.endDate)}
            {row.remainingSessions != null ? ` · ${row.remainingSessions} buổi còn lại` : ''}
          </p>
          {row.invoiceId != null && (
            <Link to={`/hoa-don/${row.invoiceId}`}>
              {counter && row.status === 'PENDING' ? 'Thu tiền' : 'Xem hóa đơn'} {row.invoiceCode}
            </Link>
          )}
        </Card>
      ))}
    </div>
  )
}
