import { Button, Card, Space, Tag } from 'antd'
import { formatVnDate, vnDateIso } from '../../trainer/trainer-time'
import type { FreezeRequest } from '../types/membership-changes'

export interface FreezeDecision {
  row: FreezeRequest
  action: 'approve' | 'reject' | 'cancel'
  title: string
}
const labels = {
  PENDING: 'Chờ duyệt',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Đã từ chối',
  CANCELLED: 'Đã hủy',
}
export function FreezeTable({
  rows,
  manager,
  pending,
  onDecide,
}: {
  rows: FreezeRequest[]
  manager: boolean
  pending: boolean
  onDecide: (decision: FreezeDecision) => void
}) {
  return (
    <div className="membership-change-grid">
      {rows.map((row) => (
        <Card key={row.id} size="small" title={row.packageName}>
          <p>{row.memberName}</p>
          <Tag>{labels[row.status]}</Tag>
          <p>
            {formatVnDate(row.fromDate)} – {formatVnDate(row.toDate)} · {row.days} ngày
          </p>
          <p>{row.reason || '—'}</p>
          <p>Người yêu cầu {row.requestedByName}</p>
          <Space wrap>
            {manager && row.status === 'PENDING' && (
              <>
                <Button
                  disabled={pending}
                  onClick={() => onDecide({ row, action: 'approve', title: 'Duyệt bảo lưu' })}
                >
                  Duyệt
                </Button>
                <Button
                  disabled={pending}
                  onClick={() => onDecide({ row, action: 'reject', title: 'Từ chối bảo lưu' })}
                >
                  Từ chối
                </Button>
              </>
            )}
            {(row.status === 'PENDING' ||
              (manager && row.status === 'APPROVED' && row.toDate >= vnDateIso())) && (
              <Button
                disabled={pending}
                onClick={() =>
                  onDecide({
                    row,
                    action: 'cancel',
                    title: row.status === 'PENDING' ? 'Hủy yêu cầu' : 'Kết thúc bảo lưu',
                  })
                }
              >
                {row.status === 'PENDING' ? 'Hủy yêu cầu' : 'Kết thúc bảo lưu'}
              </Button>
            )}
          </Space>
        </Card>
      ))}
    </div>
  )
}
