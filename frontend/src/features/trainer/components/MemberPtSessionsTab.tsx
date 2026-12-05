import { Alert, Button, Card, Empty, Popconfirm, Skeleton, Space, Tag, Typography } from 'antd'
import { useCallback, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { useClassClock } from '../../classes/class-time'
import { memberPtApi, type MemberPtSession, type MemberPtStatus } from '../api/member-pt-api'
import { trainerApiDetailMessage } from '../api/trainer-api'
import { useMemberPtActions } from '../member-pt-actions'
import { formatVnDateFromUtc, formatVnTime } from '../trainer-time'
import { MemberPtNotices } from './MemberPtNotices'

const statusLabels: Record<MemberPtStatus, { text: string; color?: string }> = {
  BOOKED: { text: 'Đã đặt', color: 'blue' },
  DONE: { text: 'Đã diễn ra', color: 'green' },
  CANCELLED: { text: 'Đã hủy' },
  NO_SHOW: { text: 'Vắng mặt', color: 'red' },
}

/** Danh sách buổi kèm mốc `revision` của sổ thao tác mà lần tải đó ứng với. */
interface LoadedSessions {
  revision: number
  list: MemberPtSession[]
}

/**
 * Hộp thoại xác nhận nằm trong khối nút của chính buổi đó. Thông báo kết quả của buổi khác chèn phía trên làm danh
 * sách dịch xuống thì hộp thoại đang mở dịch theo dòng, không đứng lại ở chỗ cũ.
 */
const besideTrigger = (trigger: HTMLElement) => trigger.parentElement ?? document.body

export function MemberPtSessionsTab() {
  const { actions, ledger } = useMemberPtActions()
  const { revision } = ledger
  // Mốc đổi (một lượt đặt hoặc hủy vừa xong) thì hàm tải đổi và danh sách tải lại tại chỗ, kể cả khi yêu cầu đó được
  // gửi từ một tab hay một lần mở trang đã bị gỡ.
  const load = useCallback(
    async (): Promise<LoadedSessions> => ({ revision, list: await memberPtApi.sessions() }),
    [revision],
  )
  const sessions = useRemoteQuery(load, undefined)
  // Giữ danh sách gần nhất trong lúc tải lại và cả khi lần tải lại lỗi, để hộp thoại đang mở không bị gỡ khỏi màn.
  const [kept, setKept] = useState<LoadedSessions>()
  if (sessions.data && sessions.data !== kept) setKept(sessions.data)
  const shown = sessions.data ?? kept
  const now = useClassClock()

  /**
   * Trạng thái và khóa của một buổi, tính cả kết quả mà danh sách đang hiện chưa kịp phản ánh: từ lúc gửi tới khi danh
   * sách tải sau đó lên màn, buổi không nhận thêm yêu cầu hủy; hủy xong thì hiện ngay Đã hủy.
   */
  function sessionView(session: MemberPtSession, dataRevision: number) {
    const cancelling = ledger.cancelling.has(session.id)
    const settled = ledger.settled.get(session.id)
    const outdated = settled !== undefined && settled.revision > dataRevision
    return {
      status: (outdated && settled.status) || session.status,
      cancelling,
      locked: cancelling || outdated,
    }
  }

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      {ledger.notices.length > 0 && <MemberPtNotices />}
      {sessions.loading && !shown && <Skeleton active />}
      {Boolean(sessions.error) && (
        <Alert
          type="error"
          showIcon
          title={trainerApiDetailMessage(sessions.error)}
          action={<Button onClick={sessions.reload}>Thử lại</Button>}
        />
      )}
      {shown?.list.length === 0 && <Empty description="Bạn chưa đặt buổi PT nào." />}
      {shown?.list.map((session) => {
        const when = `${formatVnDateFromUtc(session.startAt)}, ${formatVnTime(session.startAt)}–${formatVnTime(session.endAt)}`
        const { status, cancelling, locked } = sessionView(session, shown.revision)
        return (
          <Card key={session.id} size="small" role="article" aria-label={when}>
            <Typography.Text strong>{when}</Typography.Text>{' '}
            <Tag color={statusLabels[status].color}>{statusLabels[status].text}</Tag>
            <div>{session.trainerName}</div>
            {status === 'BOOKED' && Date.parse(session.startAt) > now.getTime() && (
              <div style={{ position: 'relative' }}>
                <Popconfirm
                  title="Hủy buổi PT này?"
                  okText="Hủy buổi"
                  cancelText="Không"
                  onConfirm={() => {
                    // Không trả promise: hộp thoại đóng ngay, nút Hủy của dòng quay cho tới khi có kết quả.
                    if (!locked) void actions.cancel(session)
                  }}
                  getPopupContainer={besideTrigger}
                  disabled={locked}
                >
                  <Button danger size="large" loading={cancelling} disabled={locked && !cancelling}>
                    Hủy
                  </Button>
                </Popconfirm>
              </div>
            )}
          </Card>
        )
      })}
    </Space>
  )
}
