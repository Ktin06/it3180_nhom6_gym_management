import { CalendarOutlined, LeftOutlined, ReloadOutlined, RightOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, Popconfirm, Skeleton, Space, Tag, Typography } from 'antd'
import { useEffect, useMemo, useState, useSyncExternalStore } from 'react'
import { trainerApi, trainerApiDetailMessage } from '../api/trainer-api'
import {
  ptSessionActionsFor,
  type PtSessionOutcome,
  type TrainerDataTopic,
} from '../trainer-actions'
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
import { useTrainerSchedule } from '../use-trainer-schedule'
import '../../../components/feature-pages.css'
import '../trainer.css'

export interface TrainerSchedulePageProps {
  api?: TrainerScheduleGateway
  now?: () => Date
}

// Hàm mặc định cố định để không tạo hàm mới mỗi lần render (xem TrainerStudentsPage).
const systemNow = () => new Date()

// Khung rảnh sửa ở màn Lịch rảnh cũng hiện trên lịch dạy, nên lịch tải lại khi một trong hai loại dữ liệu đổi.
const RELOAD_ON: readonly TrainerDataTopic[] = ['pt-sessions', 'availabilities']

/**
 * Hộp thoại xác nhận nằm trong khối nút của chính buổi đó. Thông báo kết quả của buổi khác chèn phía trên làm lưới
 * dịch xuống thì hộp thoại đang mở dịch theo dòng, không đứng lại ở chỗ cũ.
 */
const inAgendaActions = (trigger: HTMLElement) =>
  trigger.closest<HTMLElement>('.trainer-agenda-actions') ?? document.body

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

  // Khóa và kết quả xác nhận nằm ngoài component: rời màn rồi quay lại khi yêu cầu còn chờ thì vẫn còn nguyên.
  const actions = useMemo(() => ptSessionActionsFor(api), [api])
  const ledger = useSyncExternalStore(actions.subscribe, actions.getSnapshot)
  const scheduleQuery = useTrainerSchedule(api, weekQuery(thisWeek), actions, RELOAD_ON)
  const weekStart = scheduleQuery.query.from ?? thisWeek
  // Tải lại cùng tuần thì giữ lịch đang xem tới khi có lịch mới, để hộp thoại đang mở ở buổi khác không bị đóng.
  const data = scheduleQuery.shown?.schedule
  const dataRevision = scheduleQuery.shown?.revision ?? 0

  const appliedRevision = scheduleQuery.current?.revision
  useEffect(() => {
    if (appliedRevision !== undefined) actions.forgetSettledUpTo(appliedRevision)
  }, [actions, appliedRevision])

  function goToWeek(start: string) {
    actions.clearNotices()
    scheduleQuery.changeQuery(weekQuery(start))
  }

  /**
   * Trạng thái và khóa của một buổi, tính cả kết quả mà lịch đang hiện chưa kịp phản ánh: từ lúc gửi tới khi lịch
   * tải sau đó lên màn, buổi không nhận thêm thao tác; xác nhận hoặc ghi vắng xong thì hiện ngay trạng thái mới.
   */
  function sessionView(session: PtSessionScheduleItem) {
    const sending = ledger.pending.has(session.id)
    const settled = ledger.settled.get(session.id)
    const outdated = settled !== undefined && settled.revision > dataRevision
    return {
      status: (outdated && settled.status) || session.status,
      sending,
      locked: sending || outdated,
    }
  }

  function complete(session: PtSessionScheduleItem, outcome: PtSessionOutcome) {
    // Hộp thoại có thể đã mở từ trước 00:00: xét hạn theo giờ lúc bấm, không theo nhịp đồng hồ gần nhất của trang.
    const clickedAt = now()
    setCurrentTime(clickedAt)
    if (ptSessionActionState(session.startAt, clickedAt) !== 'ACTIONABLE') return
    if (sessionView(session).locked) return
    return actions.complete(session, outcome)
  }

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
    const { status, sending, locked } = sessionView(session)
    if (status !== 'BOOKED') return null
    const state = ptSessionActionState(session.startAt, currentTime)
    if (state === 'EXPIRED') {
      return (
        <Typography.Text type="warning" style={{ fontSize: 12 }}>
          Đã quá hạn xác nhận, liên hệ quản lý chi nhánh.
        </Typography.Text>
      )
    }
    if (state !== 'ACTIONABLE') return null
    return (
      <div className="trainer-agenda-actions">
        <Space size={4} wrap>
          <Popconfirm
            title="Xác nhận buổi PT đã diễn ra?"
            description="Gói của hội viên bị trừ 1 buổi."
            okText="Xác nhận"
            cancelText="Không"
            onConfirm={() => complete(session, 'DONE')}
            getPopupContainer={inAgendaActions}
            disabled={locked}
          >
            <Button size="small" type="primary" loading={sending} disabled={locked && !sending}>
              Đã diễn ra
            </Button>
          </Popconfirm>
          <Popconfirm
            title="Ghi hội viên vắng mặt?"
            description="Gói vẫn bị trừ 1 buổi, không tính hoa hồng."
            okText="Ghi vắng"
            cancelText="Không"
            onConfirm={() => complete(session, 'NO_SHOW')}
            getPopupContainer={inAgendaActions}
            disabled={locked}
          >
            <Button size="small" disabled={locked}>
              Hội viên vắng
            </Button>
          </Popconfirm>
        </Space>
      </div>
    )
  }

  function renderItem(item: AgendaItem) {
    if (item.kind === 'pt') {
      const s = item.session
      const status = PT_STATUS[sessionView(s).status]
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
        {/* Lịch cũ vẫn hiện trong lúc tải lại, nên nút này là chỗ duy nhất cho thấy đang tải. */}
        <Button
          icon={<ReloadOutlined />}
          loading={scheduleQuery.loading}
          onClick={scheduleQuery.reload}
        >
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

        {/* Một khối duy nhất: Space đánh khóa phần tử con theo vị trí, số thông báo đổi không được làm lưới lịch bị gỡ. */}
        {ledger.notices.length > 0 && (
          <Space orientation="vertical" size={8} style={{ width: '100%' }}>
            {ledger.notices.map((notice) => (
              <Alert
                key={notice.key}
                type={notice.kind}
                showIcon
                closable
                onClose={() => actions.dismissNotice(notice.key)}
                title={notice.text}
              />
            ))}
          </Space>
        )}

        {scheduleQuery.loading && !data && (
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

        {data && (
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
