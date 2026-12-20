import { Alert, Button, Popconfirm, Select, Typography } from 'antd'
import { useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { CalendarFilters, CalendarLink, ClassCalendar, ClassQueryState } from '../ClassCalendar'
import { besideTrigger, rowState, useClassActions, useStampedList } from '../class-actions'
import { dashboardApi } from '../../dashboard/api/dashboard'
import type { CalendarFilter } from '../class-api'
import { classDateKey, classNow, useClassClock } from '../class-time'
import { managerClassApi, type ManagementSession } from '../manager-class-api'
import { changeTitles, sessionRequestTitle, type SessionChange } from '../session-change'
import { ClassNotices } from './ClassNotices'
import { SessionChangeForm } from './SessionChangeForm'

const changes: SessionChange[] = ['time', 'room', 'capacity']

/** Một tuần trước (để sửa điểm danh) và hai tuần tới (các buổi đã sinh). */
function defaultRange(now: Date) {
  const day = (offset: number) => classDateKey(new Date(now.getTime() + offset * 86_400_000))
  return { from: day(-7), to: day(14) }
}

/**
 * Buổi học của một chi nhánh. Quản lý không truyền `branchId`: API luôn trả chi nhánh của họ, nên lịch không phải chờ
 * danh sách phòng. Phòng chỉ cần cho form đổi phòng; tải lỗi thì báo và cho thử lại, lịch vẫn dùng được.
 */
function BranchSessions({
  branchId,
  canEditAttendance,
}: {
  branchId?: number
  canEditAttendance: boolean
}) {
  const rooms = useRemoteQuery(managerClassApi.rooms, branchId)
  const now = useClassClock()
  const { actions, ledger, busy } = useClassActions('sessions')
  const [initial] = useState<CalendarFilter>(() => ({ ...defaultRange(now), branchId }))
  const calendar = useStampedList(managerClassApi.sessions, initial, ledger.revision)
  const [editing, setEditing] = useState<{ id: number; kind: SessionChange }>()
  // Giờ đọc lúc bấm, khi nó cho thấy một buổi đã bắt đầu mà nhịp 15 giây của đồng hồ trang chưa tới.
  const [checkedAt, setCheckedAt] = useState(0)
  const clock = Math.max(now.getTime(), checkedAt)
  const loaded = calendar.shown
  // Buổi vừa hủy xong hiện ngay Đã hủy, không chờ danh sách mới.
  const sessions = loaded?.data.map((session): ManagementSession => {
    const { becomes } = rowState(ledger, session.id, loaded.revision)
    return becomes === 'CANCELLED' ? { ...session, status: 'CANCELLED', occupied: 0 } : session
  })

  /** Hộp thoại hay form mở từ trước giờ bắt đầu mà bấm sau giờ bắt đầu thì không gửi. */
  const refuseStarted = (session: ManagementSession) => () => {
    const at = classNow().getTime()
    if (Date.parse(session.startAt) > at) return undefined
    setCheckedAt(at)
    return 'Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.'
  }

  function sessionActions(session: ManagementSession) {
    if (session.status === 'CANCELLED' || !loaded) return null
    const upcoming = Date.parse(session.startAt) > clock
    const dayOver = classDateKey(new Date(clock)) > classDateKey(session.startAt)
    if (!upcoming)
      return (
        canEditAttendance &&
        dayOver && (
          <CalendarLink to={`/classes/${session.id}/diem-danh`}>Sửa điểm danh</CalendarLink>
        )
      )
    const { sending, locked } = rowState(ledger, session.id, loaded.revision)
    if (editing?.id === session.id)
      return (
        <SessionChangeForm
          session={session}
          kind={editing.kind}
          rooms={rooms.data ?? []}
          saving={sending === editing.kind}
          blocked={busy || locked}
          onSubmit={(action, success) => {
            const saving = editing
            // Chỉ đóng form vừa lưu; form khác mở trong lúc chờ vẫn giữ nguyên.
            void actions
              .run({
                row: session.id,
                what: saving.kind,
                title: sessionRequestTitle(saving.kind, session),
                action,
                success,
                refuse: refuseStarted(session),
              })
              .then((saved) => saved && setEditing((open) => (open === saving ? undefined : open)))
          }}
          onCancel={() => setEditing(undefined)}
        />
      )
    return (
      <>
        {changes.map((kind) => (
          <Button
            key={kind}
            loading={sending === kind}
            disabled={locked && sending !== kind}
            onClick={() => setEditing({ id: session.id, kind })}
          >
            {changeTitles[kind]}
          </Button>
        ))}
        <Popconfirm
          title="Hủy buổi học này?"
          description="Các chỗ đã đặt bị hủy, không tính vi phạm."
          okText="Hủy buổi"
          cancelText="Không"
          getPopupContainer={besideTrigger}
          disabled={busy || locked}
          onConfirm={() => {
            // Không trả promise: hộp thoại đóng ngay, nút Hủy buổi của dòng quay cho tới khi có kết quả.
            void actions.run({
              row: session.id,
              what: 'cancel',
              title: sessionRequestTitle('cancel', session),
              action: () => managerClassApi.cancelSession(session.id),
              success: 'Đã hủy buổi học.',
              becomes: 'CANCELLED',
              refuse: refuseStarted(session),
            })
          }}
        >
          <Button
            danger
            loading={sending === 'cancel'}
            disabled={(busy || locked) && sending !== 'cancel'}
          >
            Hủy buổi
          </Button>
        </Popconfirm>
      </>
    )
  }

  return (
    <>
      {Boolean(rooms.error) && (
        <Alert
          type="warning"
          title="Chưa tải được danh sách phòng."
          action={<Button onClick={rooms.reload}>Thử lại</Button>}
        />
      )}
      <CalendarFilters
        initial={calendar.query}
        onApply={(filter) => {
          // Xem lịch theo bộ lọc mới thì danh sách được thay hẳn, form đang mở đóng theo.
          setEditing(undefined)
          calendar.changeQuery({ ...filter, branchId })
        }}
      />
      <ClassNotices actions={actions} ledger={ledger} />
      <ClassQueryState
        {...calendar}
        empty={!sessions?.length}
        emptyLabel="Không có buổi học trong khoảng ngày đã chọn."
      />
      <ClassCalendar
        sessions={sessions ?? []}
        meta={(session) => (
          <div>
            <Typography.Text type="secondary">
              Sĩ số {session.occupied}/{session.capacity}
            </Typography.Text>
          </div>
        )}
        action={sessionActions}
      />
    </>
  )
}

/** Quản lý chi nhánh: API tự lấy chi nhánh của họ. */
export function ManagerSessionTab() {
  return (
    <div className="class-calendar-page">
      <BranchSessions canEditAttendance />
    </div>
  )
}

/** Chủ chuỗi: chọn chi nhánh rồi đổi hoặc hủy từng buổi (AC-F8.7.1-08). */
export function OwnerSessionTab() {
  const branches = useRemoteQuery(dashboardApi.branches, undefined)
  const [selected, setSelected] = useState<number>()
  const branchId = selected ?? branches.data?.[0]?.id
  return (
    <div className="class-calendar-page">
      <ClassQueryState
        {...branches}
        empty={branches.data?.length === 0}
        emptyLabel="Chưa có chi nhánh."
      />
      {branches.data && branchId !== undefined && (
        <>
          <div className="class-calendar-field">
            <label htmlFor="owner-class-branch">Chi nhánh</label>
            <Select
              id="owner-class-branch"
              size="large"
              value={branchId}
              onChange={setSelected}
              options={branches.data.map(({ id, name }) => ({ value: id, label: name }))}
            />
          </div>
          <BranchSessions key={branchId} branchId={branchId} canEditAttendance={false} />
        </>
      )}
    </div>
  )
}
