import { CalendarOutlined, LeftOutlined, ReloadOutlined, RightOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, Popconfirm, Skeleton, Space, Tag, Typography } from 'antd'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { trainerApi, trainerApiDetailMessage } from '../api/trainer-api'
import {
  DAY_OF_WEEK_LABELS,
  addIsoDays,
  formatClockTime,
  formatVnDate,
  formatVnTime,
  ptSessionActionState,
  startOfIsoWeek,
  vnDateIso,
} from '../trainer-time'
import type {
  ClassSessionScheduleItem,
  PtSessionScheduleItem,
  PtSessionStatus,
  TrainerScheduleGateway,
  TrainerScheduleQuery,
} from '../types/trainer'
import '../../../components/feature-pages.css'
import '../trainer.css'

export interface TrainerSchedulePageProps {
  api?: TrainerScheduleGateway
  now?: () => Date
}

// Hàm mặc định cố định để không tạo hàm mới mỗi lần render (xem TrainerStudentsPage).
const systemNow = () => new Date()

const PT_STATUS: Record<PtSessionStatus, { label: string; color: string }> = {
  BOOKED: { label: 'Đã đặt', color: 'blue' },
  DONE: { label: 'Đã diễn ra', color: 'green' },
  NO_SHOW: { label: 'Hội viên vắng', color: 'orange' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
}

type AgendaItem =
  | { kind: 'pt'; startAt: string; session: PtSessionScheduleItem }
  | { kind: 'class'; startAt: string; session: ClassSessionScheduleItem }

function weekQuery(weekStart: string): TrainerScheduleQuery {
  return { from: weekStart, to: addIsoDays(weekStart, 6) }
}

function timeRange(startAt: string, endAt: string): string {
  return `${formatVnTime(startAt)}–${formatVnTime(endAt)}`
}

/**
 * Trang Lịch dạy (M-02): khung rảnh, buổi PT và buổi lớp nhóm trong tuần (UC-F9.1); xác nhận buổi PT đã diễn ra
 * hoặc ghi hội viên vắng từ giờ bắt đầu tới 23:59 cùng ngày giờ Việt Nam (UC-F9.3, BR-F9.18, BR-F9.19).
 */
export function TrainerSchedulePage({
  api = trainerApi,
  now = systemNow,
}: TrainerSchedulePageProps) {
  // Nút xác nhận và tuần hiện tại phụ thuộc đồng hồ: cập nhật định kỳ để trang đang mở không giữ trạng thái cũ.
  const [currentTime, setCurrentTime] = useState(now)
  useEffect(() => {
    const timer = window.setInterval(() => setCurrentTime(now()), 15_000)
    return () => window.clearInterval(timer)
  }, [now])
  const today = vnDateIso(currentTime)
  const thisWeek = startOfIsoWeek(today)
  const load = useCallback((query: TrainerScheduleQuery) => api.getSchedule(query), [api])
  const scheduleQuery = useRemoteQuery(load, weekQuery(thisWeek))
  const weekStart = scheduleQuery.query.from ?? thisWeek

  // Khóa theo từng buổi: buổi khác xong trước không được mở khóa buổi đang chờ; ref chặn cả lần bấm liền.
  const pendingIds = useRef(new Set<number>())
  const [busyIds, setBusyIds] = useState<ReadonlySet<number>>(() => new Set())
  const [actionError, setActionError] = useState<string>()
  const [successText, setSuccessText] = useState<string>()

  function goToWeek(start: string) {
    setActionError(undefined)
    setSuccessText(undefined)
    scheduleQuery.changeQuery(weekQuery(start))
  }

  async function complete(session: PtSessionScheduleItem, outcome: 'DONE' | 'NO_SHOW') {
    if (pendingIds.current.has(session.id)) return
    pendingIds.current.add(session.id)
    setBusyIds(new Set(pendingIds.current))
    setActionError(undefined)
    setSuccessText(undefined)
    try {
      if (outcome === 'DONE') {
        await api.confirmPtSession(session.id)
        setSuccessText(`Đã xác nhận buổi PT với ${session.memberName} đã diễn ra.`)
      } else {
        await api.markPtSessionNoShow(session.id)
        setSuccessText(`Đã ghi ${session.memberName} vắng mặt buổi PT.`)
      }
    } catch (cause) {
      setActionError(trainerApiDetailMessage(cause))
    } finally {
      pendingIds.current.delete(session.id)
      setBusyIds(new Set(pendingIds.current))
      scheduleQuery.reload()
    }
  }

  const data = scheduleQuery.data
  const days = Array.from({ length: 7 }, (_, index) => {
    const date = addIsoDays(weekStart, index)
    const dayOfWeek = index + 1
    const agenda: AgendaItem[] = [
      ...(data?.ptSessions ?? [])
        .filter((s) => vnDateIso(new Date(s.startAt)) === date)
        .map((s): AgendaItem => ({ kind: 'pt', startAt: s.startAt, session: s })),
      ...(data?.classSessions ?? [])
        .filter((s) => vnDateIso(new Date(s.startAt)) === date)
        .map((s): AgendaItem => ({ kind: 'class', startAt: s.startAt, session: s })),
    ].sort((a, b) => a.startAt.localeCompare(b.startAt))
    const slots = (data?.availabilities ?? [])
      .filter((slot) => slot.dayOfWeek === dayOfWeek)
      .sort((a, b) => a.startTime.localeCompare(b.startTime))
    return { date, dayOfWeek, agenda, slots }
  })

  function renderPtActions(session: PtSessionScheduleItem) {
    if (session.status !== 'BOOKED') return null
    const state = ptSessionActionState(session.startAt, currentTime)
    if (state === 'EXPIRED') {
      return (
        <Typography.Text type="warning" style={{ fontSize: 12 }}>
          Đã quá hạn xác nhận, liên hệ quản lý chi nhánh.
        </Typography.Text>
      )
    }
    if (state !== 'ACTIONABLE') return null
    const busy = busyIds.has(session.id)
    return (
      <Space size={4} wrap>
        <Popconfirm
          title="Xác nhận buổi PT đã diễn ra?"
          description="Gói của hội viên bị trừ 1 buổi."
          okText="Xác nhận"
          cancelText="Không"
          onConfirm={() => complete(session, 'DONE')}
          disabled={busy}
        >
          <Button size="small" type="primary" loading={busy}>
            Đã diễn ra
          </Button>
        </Popconfirm>
        <Popconfirm
          title="Ghi hội viên vắng mặt?"
          description="Gói vẫn bị trừ 1 buổi, không tính hoa hồng."
          okText="Ghi vắng"
          cancelText="Không"
          onConfirm={() => complete(session, 'NO_SHOW')}
          disabled={busy}
        >
          <Button size="small" disabled={busy}>
            Hội viên vắng
          </Button>
        </Popconfirm>
      </Space>
    )
  }

  function renderItem(item: AgendaItem) {
    if (item.kind === 'pt') {
      const s = item.session
      const status = PT_STATUS[s.status]
      return (
        <li key={`pt-${s.id}`} className="trainer-agenda-item trainer-agenda-item--pt">
          <Space size={6} wrap>
            <Typography.Text strong>{timeRange(s.startAt, s.endAt)}</Typography.Text>
            <Tag color="cyan">PT 1-1</Tag>
            <Tag color={status.color}>{status.label}</Tag>
          </Space>
          <Typography.Text>
            {s.memberName} ({s.memberCode})
          </Typography.Text>
          {renderPtActions(s)}
        </li>
      )
    }
    const s = item.session
    return (
      <li key={`class-${s.id}`} className="trainer-agenda-item trainer-agenda-item--class">
        <Space size={6} wrap>
          <Typography.Text strong>{timeRange(s.startAt, s.endAt)}</Typography.Text>
          <Tag color="purple">Lớp nhóm</Tag>
          {s.status === 'CANCELLED' && <Tag>Đã hủy</Tag>}
        </Space>
        <Typography.Text>
          {s.classTypeName} · {s.roomName}
        </Typography.Text>
      </li>
    )
  }

  return (
    <section className="feature-page" aria-labelledby="trainer-schedule-heading">
      <div className="trainer-page-header">
        <div>
          <Typography.Title level={2} id="trainer-schedule-heading" style={{ marginBottom: 4 }}>
            <CalendarOutlined /> Lịch dạy
          </Typography.Title>
          <Typography.Text type="secondary">
            Khung rảnh, buổi PT 1-1 và buổi lớp nhóm được phân công trong tuần.
          </Typography.Text>
        </div>
        <Button icon={<ReloadOutlined />} onClick={scheduleQuery.reload}>
          Tải lại
        </Button>
      </div>

      <Space orientation="vertical" size={16} style={{ width: '100%' }}>
        <Card size="small">
          <div className="trainer-week-bar">
            <Typography.Text strong>
              Tuần {formatVnDate(weekStart)} – {formatVnDate(addIsoDays(weekStart, 6))}
            </Typography.Text>
            <Space size={4} wrap>
              <Button icon={<LeftOutlined />} onClick={() => goToWeek(addIsoDays(weekStart, -7))}>
                Tuần trước
              </Button>
              <Button onClick={() => goToWeek(thisWeek)} disabled={weekStart === thisWeek}>
                Tuần này
              </Button>
              <Button onClick={() => goToWeek(addIsoDays(weekStart, 7))}>
                Tuần sau <RightOutlined />
              </Button>
            </Space>
          </div>
        </Card>

        {successText && (
          <Alert
            type="success"
            showIcon
            closable
            onClose={() => setSuccessText(undefined)}
            title={successText}
          />
        )}
        {actionError && (
          <Alert
            type="error"
            showIcon
            closable
            onClose={() => setActionError(undefined)}
            title={actionError}
          />
        )}

        {scheduleQuery.loading && (
          <Card>
            <Skeleton active />
          </Card>
        )}

        {Boolean(scheduleQuery.error) && (
          <Alert
            type="error"
            showIcon
            title={trainerApiDetailMessage(scheduleQuery.error)}
            action={
              <Button size="small" onClick={scheduleQuery.reload}>
                Thử lại
              </Button>
            }
          />
        )}

        {!scheduleQuery.loading && !scheduleQuery.error && (
          <div className="trainer-day-grid">
            {days.map((day) => (
              <Card
                key={day.date}
                size="small"
                className={day.date === today ? 'trainer-day-card--today' : undefined}
                title={
                  <Space size={6} wrap>
                    <span>
                      {DAY_OF_WEEK_LABELS[day.dayOfWeek]} {formatVnDate(day.date)}
                    </span>
                    {day.date === today && <Tag color="blue">Hôm nay</Tag>}
                  </Space>
                }
              >
                <section aria-label={`Lịch ngày ${formatVnDate(day.date)}`}>
                  <Space orientation="vertical" size={8} style={{ width: '100%' }}>
                    {day.slots.length > 0 && (
                      <Space size={4} wrap>
                        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                          Khung rảnh:
                        </Typography.Text>
                        {day.slots.map((slot) => (
                          <Tag key={slot.id}>
                            {formatClockTime(slot.startTime)}–{formatClockTime(slot.endTime)}
                          </Tag>
                        ))}
                      </Space>
                    )}
                    {day.agenda.length > 0 ? (
                      <ul className="trainer-agenda">{day.agenda.map(renderItem)}</ul>
                    ) : (
                      <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có buổi dạy" />
                    )}
                  </Space>
                </section>
              </Card>
            ))}
          </div>
        )}
      </Space>
    </section>
  )
}
