import { Alert, Button, Card, Empty, Popconfirm, Skeleton, Space, Tag, Typography } from 'antd'
import { useCallback, useRef, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { useClassClock } from '../../classes/class-time'
import { memberPtApi, type MemberPtSession, type MemberPtStatus } from '../api/member-pt-api'
import { trainerApiDetailMessage } from '../api/trainer-api'
import { formatVnDateFromUtc, formatVnTime } from '../trainer-time'

const statusLabels: Record<MemberPtStatus, { text: string; color?: string }> = {
  BOOKED: { text: 'Đã đặt', color: 'blue' },
  DONE: { text: 'Đã diễn ra', color: 'green' },
  CANCELLED: { text: 'Đã hủy' },
  NO_SHOW: { text: 'Vắng mặt', color: 'red' },
}

export function MemberPtSessionsTab({
  version,
  onChanged,
}: {
  version: number
  onChanged: () => void
}) {
  // version đổi thì hàm tải đổi: tải lại nhưng vẫn giữ danh sách, thông báo và nút đang chạy.
  const load = useCallback(() => {
    void version
    return memberPtApi.sessions()
  }, [version])
  const sessions = useRemoteQuery(load, undefined)
  const now = useClassClock()
  const [pending, setPending] = useState<number>()
  const running = useRef(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string }>()

  async function cancel(session: MemberPtSession) {
    if (running.current) return
    running.current = true
    setPending(session.id)
    setFeedback(undefined)
    try {
      await memberPtApi.cancel(session.id)
      setFeedback({ type: 'success', text: 'Đã hủy buổi PT.' })
    } catch (error) {
      setFeedback({ type: 'error', text: trainerApiDetailMessage(error) })
    } finally {
      running.current = false
      setPending(undefined)
      onChanged()
    }
  }

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      {feedback && <Alert showIcon type={feedback.type} title={feedback.text} />}
      {sessions.loading && <Skeleton active />}
      {Boolean(sessions.error) && (
        <Alert
          type="error"
          showIcon
          title={trainerApiDetailMessage(sessions.error)}
          action={<Button onClick={sessions.reload}>Thử lại</Button>}
        />
      )}
      {sessions.data?.length === 0 && <Empty description="Bạn chưa đặt buổi PT nào." />}
      {sessions.data?.map((session) => {
        const when = `${formatVnDateFromUtc(session.startAt)}, ${formatVnTime(session.startAt)}–${formatVnTime(session.endAt)}`
        return (
          <Card key={session.id} size="small" role="article" aria-label={when}>
            <Typography.Text strong>{when}</Typography.Text>{' '}
            <Tag color={statusLabels[session.status].color}>
              {statusLabels[session.status].text}
            </Tag>
            <div>{session.trainerName}</div>
            {session.status === 'BOOKED' && Date.parse(session.startAt) > now.getTime() && (
              <Popconfirm
                title="Hủy buổi PT này?"
                okText="Hủy buổi"
                cancelText="Không"
                onConfirm={() => cancel(session)}
              >
                <Button danger size="large" loading={pending === session.id}>
                  Hủy
                </Button>
              </Popconfirm>
            )}
          </Card>
        )
      })}
    </Space>
  )
}
