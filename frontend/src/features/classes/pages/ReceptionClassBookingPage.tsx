import { Alert, Button, Card, Input, Popconfirm, Space, Tag, Typography } from 'antd'
import { useCallback, useContext, useRef, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import '../../../components/feature-pages.css'
import { StaffMemberLookup } from '../../../components/StaffMemberLookup'
import { useRemoteQuery } from '../../../services/use-remote-query'
import type { MemberSummary } from '../../members/types/member'
import { CalendarFilters, ClassCalendar, ClassQueryState } from '../ClassCalendar'
import type { CalendarSession } from '../class-api'
import { classTimeRange, currentWeek, useClassClock } from '../class-time'
import {
  receptionBookingApi,
  receptionBookingErrorMessage,
  type ClassBookingDto,
  type ReceptionBookingGateway,
} from '../reception-booking-api'
import '../class-calendar.css'

export interface ReceptionClassBookingPageProps {
  api?: ReceptionBookingGateway
}

function sessionCanBeBooked(session: CalendarSession, now: Date) {
  return (
    ['SCHEDULED', 'RESCHEDULED'].includes(session.status) &&
    Date.parse(session.startAt) > now.getTime()
  )
}

function formatCancelFeedback(cancelled: ClassBookingDto): {
  type: 'success' | 'warning'
  text: string
} {
  if (cancelled.isLateCancel) {
    const lockNote = cancelled.bookingLockedUntil
      ? ` Tài khoản bị khóa đặt lớp đến ${new Date(cancelled.bookingLockedUntil).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })}.`
      : ''
    return {
      type: 'warning',
      text: `Đã hủy hộ chỗ #${cancelled.id} (hủy sát giờ — đã ghi nhận vi phạm).${lockNote}`,
    }
  }
  return {
    type: 'success',
    text: `Đã hủy hộ chỗ đặt #${cancelled.id} thành công.`,
  }
}

/**
 * Màn hình Lễ tân đặt hộ và hủy hộ lớp học nhóm M-05 (`/classes/dat-ho`, F8).
 */
export function ReceptionClassBookingPage({
  api = receptionBookingApi,
}: ReceptionClassBookingPageProps = {}) {
  const auth = useContext(AuthContext)
  const role = auth?.user?.role
  const now = useClassClock()

  const loadBranches = useCallback(() => api.branches(), [api])
  const loadSessions = useCallback((filter: Parameters<ReceptionBookingGateway['upcomingSessions']>[0]) => api.upcomingSessions(filter), [api])

  const branches = useRemoteQuery(loadBranches, undefined)
  const calendar = useRemoteQuery(loadSessions, currentWeek(now))

  const [selectedMember, setSelectedMember] = useState<MemberSummary | null>(null)
  const [bookingsByMember, setBookingsByMember] = useState<
    Record<number, Record<number, ClassBookingDto>>
  >({})
  const [pendingKey, setPendingKey] = useState<string>()
  const runningRef = useRef(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'warning' | 'error'; text: string }>()

  const [lookupInput, setLookupInput] = useState('')
  const [lookedUpBooking, setLookedUpBooking] = useState<ClassBookingDto | null>(null)

  const upcomingSessions = (calendar.data ?? []).filter((session) => sessionCanBeBooked(session, now))
  const memberBookings = selectedMember ? (bookingsByMember[selectedMember.id] ?? {}) : {}

  async function handleBook(session: CalendarSession) {
    if (!selectedMember || runningRef.current) return
    runningRef.current = true
    setPendingKey(`book-${session.id}`)
    setFeedback(undefined)
    try {
      const booking = await api.bookForMember(session.id, selectedMember.id)
      setBookingsByMember((prev) => ({
        ...prev,
        [selectedMember.id]: {
          ...(prev[selectedMember.id] ?? {}),
          [session.id]: booking,
        },
      }))
      setFeedback({
        type: 'success',
        text: `Đã đặt hộ lớp ${session.className} (${classTimeRange(session.startAt, session.endAt)}) cho ${selectedMember.fullName} — mã chỗ #${booking.id}.`,
      })
    } catch (error) {
      setFeedback({ type: 'error', text: receptionBookingErrorMessage(error) })
    } finally {
      runningRef.current = false
      setPendingKey(undefined)
    }
  }

  async function handleCancel(bookingId: number, session?: CalendarSession) {
    if (runningRef.current) return
    runningRef.current = true
    setPendingKey(`cancel-${bookingId}`)
    setFeedback(undefined)
    try {
      const cancelled = await api.cancelBooking(bookingId)
      if (session && selectedMember) {
        setBookingsByMember((prev) => ({
          ...prev,
          [selectedMember.id]: {
            ...(prev[selectedMember.id] ?? {}),
            [session.id]: cancelled,
          },
        }))
      }
      if (lookedUpBooking?.id === cancelled.id) {
        setLookedUpBooking(cancelled)
      }
      setFeedback(formatCancelFeedback(cancelled))
    } catch (error) {
      setFeedback({ type: 'error', text: receptionBookingErrorMessage(error) })
    } finally {
      runningRef.current = false
      setPendingKey(undefined)
    }
  }

  function parseBookingId(): number | null {
    const num = Number(lookupInput.trim())
    if (!Number.isInteger(num) || num <= 0) {
      setFeedback({ type: 'error', text: 'Vui lòng nhập mã chỗ đặt là số nguyên dương.' })
      return null
    }
    return num
  }

  async function handleLookupBooking() {
    const bookingId = parseBookingId()
    if (!bookingId || runningRef.current) return
    runningRef.current = true
    setPendingKey('lookup')
    setFeedback(undefined)
    try {
      const booking = await api.bookingDetail(bookingId)
      setLookedUpBooking(booking)
    } catch (error) {
      setLookedUpBooking(null)
      setFeedback({ type: 'error', text: receptionBookingErrorMessage(error) })
    } finally {
      runningRef.current = false
      setPendingKey(undefined)
    }
  }

  async function handleCancelByLookup() {
    const bookingId = parseBookingId()
    if (!bookingId) return
    await handleCancel(bookingId)
  }

  return (
    <section className="feature-page class-calendar-page" aria-labelledby="reception-class-heading">
      <div className="feature-heading">
        <div>
          <Typography.Title level={2} id="reception-class-heading" style={{ marginBottom: 4 }}>
            Đặt và hủy lớp hộ tại quầy
          </Typography.Title>
          <Typography.Text type="secondary">
            Giờ Việt Nam · Tìm hội viên, xem các buổi lớp sắp tới và thao tác đặt hộ hoặc hủy hộ
          </Typography.Text>
        </div>
      </div>

      {role === 'BRANCH_MANAGER' && (
        <Alert
          type="info"
          showIcon
          title="Quyền thao tác đặt/hủy lớp hộ"
          description="Backend hiện chỉ cho phép Lễ tân (RECEPTIONIST) thực hiện đặt và hủy chỗ lớp hộ; nếu quản lý bấm thao tác, hệ thống sẽ hiển thị phản hồi trực tiếp từ máy chủ."
          style={{ marginBottom: 16 }}
        />
      )}

      <div className="feature-content">
        <StaffMemberLookup
          searchMembers={api.searchMembers}
          selectedMember={selectedMember}
          onSelect={(member) => {
            setSelectedMember(member)
            setFeedback(undefined)
          }}
          onClear={() => setSelectedMember(null)}
          formatError={receptionBookingErrorMessage}
        />

        {feedback && (
          <Alert
            showIcon
            type={feedback.type}
            title={feedback.text}
            closable
            onClose={() => setFeedback(undefined)}
            style={{ marginBottom: 16 }}
          />
        )}

        <Card
          title="Buổi lớp sắp tới"
          size="small"
          style={{ marginBottom: 16 }}
          extra={
            !selectedMember && (
              <Typography.Text type="warning">
                Chọn hội viên trước khi bấm Đặt hộ
              </Typography.Text>
            )
          }
        >
          <CalendarFilters
            initial={calendar.query}
            branches={branches.data}
            onApply={(filter) => {
              if (!runningRef.current) calendar.changeQuery(filter)
            }}
          />

          <ClassQueryState
            {...calendar}
            empty={!upcomingSessions.length}
            emptyLabel="Không có buổi lớp sắp tới trong khoảng ngày đã chọn."
          />

          <ClassCalendar
            sessions={upcomingSessions}
            action={(session) => {
              const booked = memberBookings[session.id]
              const activeBooked = booked && booked.status === 'BOOKED' ? booked : undefined
              return (
                <Space wrap>
                  {booked && (
                    <Tag color={booked.status === 'BOOKED' ? 'green' : 'default'}>
                      {booked.status === 'BOOKED'
                        ? `Đã đặt (#${booked.id})`
                        : `Đã hủy (#${booked.id})`}
                    </Tag>
                  )}
                  {activeBooked ? (
                    <Popconfirm
                      title="Hủy chỗ đã đặt hộ?"
                      description="Hủy sát giờ quy định có thể ghi nhận vi phạm cho hội viên."
                      okText="Xác nhận hủy"
                      cancelText="Giữ lại"
                      okButtonProps={{ danger: true }}
                      onConfirm={() => void handleCancel(activeBooked.id, session)}
                    >
                      <Button
                        danger
                        aria-label={`Hủy hộ ${session.className}`}
                        loading={pendingKey === `cancel-${activeBooked.id}`}
                        disabled={pendingKey !== undefined}
                      >
                        Hủy hộ
                      </Button>
                    </Popconfirm>
                  ) : (
                    <Button
                      type="primary"
                      aria-label={`Đặt hộ ${session.className}`}
                      disabled={!selectedMember || pendingKey !== undefined}
                      loading={pendingKey === `book-${session.id}`}
                      onClick={() => void handleBook(session)}
                    >
                      Đặt hộ
                    </Button>
                  )}
                </Space>
              )
            }}
          />
        </Card>

        <section aria-label="Tra cứu và hủy theo mã chỗ đặt">
          <Card title="Tra cứu và hủy theo mã chỗ đặt" size="small">
            <div className="feature-filters" style={{ marginBottom: 8 }}>
              <div className="feature-filter">
                <label htmlFor="lookup-booking-id">Mã chỗ đặt</label>
                <Input
                  id="lookup-booking-id"
                  placeholder="Nhập ID chỗ đặt (vd 91)"
                  value={lookupInput}
                  onChange={(e) => setLookupInput(e.target.value)}
                />
              </div>
              <Button
                onClick={() => void handleLookupBooking()}
                loading={pendingKey === 'lookup'}
                disabled={pendingKey !== undefined}
              >
                Tra cứu
              </Button>
              <Button
                danger
                onClick={() => void handleCancelByLookup()}
                loading={pendingKey === `cancel-${lookupInput.trim()}`}
                disabled={pendingKey !== undefined}
              >
                Hủy theo mã
              </Button>
            </div>

            {lookedUpBooking && (
              <div style={{ marginTop: 8 }}>
                <Typography.Text>
                  Chỗ đặt <strong>#{lookedUpBooking.id}</strong> · Buổi lớp #
                  {lookedUpBooking.classSessionId} · Hội viên #{lookedUpBooking.memberId} · Trạng
                  thái: <Tag>{lookedUpBooking.status}</Tag>
                </Typography.Text>
              </div>
            )}
          </Card>
        </section>
      </div>
    </section>
  )
}
