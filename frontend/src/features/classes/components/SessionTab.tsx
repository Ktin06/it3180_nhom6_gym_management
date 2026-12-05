import { Alert, Button, Popconfirm, Select } from 'antd'
import { useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { CalendarFilters, CalendarLink, ClassCalendar, ClassQueryState } from '../ClassCalendar'
import { classApi, type CalendarFilter, type CalendarSession } from '../class-api'
import { classDateKey, useClassClock } from '../class-time'
import { managerClassApi, type RoomOption } from '../manager-class-api'
import { useClassAction } from '../use-class-action'
import { changeTitles, type SessionChange } from '../session-change'
import { SessionChangeForm } from './SessionChangeForm'

const changes: SessionChange[] = ['time', 'room', 'capacity']

/** Một tuần trước (để sửa điểm danh) và hai tuần tới (các buổi đã sinh). */
function defaultRange(now: Date) {
  const day = (offset: number) => classDateKey(new Date(now.getTime() + offset * 86_400_000))
  return { from: day(-7), to: day(14) }
}

function BranchSessions({
  branchId,
  rooms,
  canEditAttendance,
}: {
  branchId: number
  rooms: RoomOption[]
  canEditAttendance: boolean
}) {
  const now = useClassClock()
  const [initial] = useState<CalendarFilter>(() => ({ ...defaultRange(now), branchId }))
  const calendar = useRemoteQuery(classApi.publicCalendar, initial)
  const action = useClassAction(calendar.reload)
  const [editing, setEditing] = useState<{ id: number; kind: SessionChange }>()
  // Tải lại cùng bộ lọc (sau một thao tác) thì giữ danh sách cũ tới khi có dữ liệu mới,
  // để form đang mở ở buổi khác không bị gỡ khỏi màn hình và mất dữ liệu đang nhập.
  const [shown, setShown] = useState<{ query: CalendarFilter; sessions: CalendarSession[] }>()
  if (calendar.data && calendar.data !== shown?.sessions)
    setShown({ query: calendar.query, sessions: calendar.data })
  const sessions =
    calendar.data ??
    (calendar.loading && shown?.query === calendar.query ? shown.sessions : undefined)

  function sessionActions(session: CalendarSession) {
    if (session.status === 'CANCELLED') return null
    const upcoming = Date.parse(session.startAt) > now.getTime()
    const dayOver = classDateKey(now) > classDateKey(session.startAt)
    if (!upcoming)
      return (
        canEditAttendance &&
        dayOver && (
          <CalendarLink to={`/classes/${session.id}/diem-danh`}>Sửa điểm danh</CalendarLink>
        )
      )
    if (editing?.id === session.id)
      return (
        <SessionChangeForm
          session={session}
          kind={editing.kind}
          rooms={rooms}
          pending={action.pending}
          onSubmit={(run, success) => {
            const saving = editing
            // Chỉ đóng form vừa lưu; form khác mở trong lúc chờ vẫn giữ nguyên.
            void action
              .run(run, success)
              .then((saved) => saved && setEditing((open) => (open === saving ? undefined : open)))
          }}
          onCancel={() => setEditing(undefined)}
        />
      )
    return (
      <>
        {changes.map((kind) => (
          <Button key={kind} onClick={() => setEditing({ id: session.id, kind })}>
            {changeTitles[kind]}
          </Button>
        ))}
        <Popconfirm
          title="Hủy buổi học này?"
          description="Các chỗ đã đặt bị hủy, không tính vi phạm."
          okText="Hủy buổi"
          cancelText="Không"
          onConfirm={() =>
            action.run(() => managerClassApi.cancelSession(session.id), 'Đã hủy buổi học.')
          }
        >
          <Button danger disabled={action.pending}>
            Hủy buổi
          </Button>
        </Popconfirm>
      </>
    )
  }

  return (
    <>
      <CalendarFilters
        initial={calendar.query}
        onApply={(filter) => calendar.changeQuery({ ...filter, branchId })}
      />
      {action.feedback && (
        <Alert showIcon type={action.feedback.type} title={action.feedback.text} />
      )}
      <ClassQueryState
        {...calendar}
        loading={calendar.loading && !sessions}
        empty={!sessions?.length}
        emptyLabel="Không có buổi học trong khoảng ngày đã chọn."
      />
      <ClassCalendar sessions={sessions ?? []} action={sessionActions} />
    </>
  )
}

/** Quản lý chi nhánh: chi nhánh lấy theo danh sách phòng của chính mình. */
export function ManagerSessionTab() {
  const rooms = useRemoteQuery(managerClassApi.rooms, undefined)
  const branchId = rooms.data?.[0]?.branchId
  return (
    <div className="class-calendar-page">
      <ClassQueryState
        {...rooms}
        empty={rooms.data?.length === 0}
        emptyLabel="Chi nhánh chưa có phòng nên chưa có buổi học."
      />
      {rooms.data && branchId !== undefined && (
        <BranchSessions branchId={branchId} rooms={rooms.data} canEditAttendance />
      )}
    </div>
  )
}

/** Chủ chuỗi: chọn chi nhánh rồi đổi hoặc hủy từng buổi (AC-F8.7.1-08). */
export function OwnerSessionTab() {
  const branches = useRemoteQuery(classApi.branches, undefined)
  const [selected, setSelected] = useState<number>()
  const branchId = selected ?? branches.data?.[0]?.id
  return (
    <div className="class-calendar-page">
      <ClassQueryState
        {...branches}
        empty={branches.data?.length === 0}
        emptyLabel="Chưa có chi nhánh đang hoạt động."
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
          <OwnerBranchSessions key={branchId} branchId={branchId} />
        </>
      )}
    </div>
  )
}

function OwnerBranchSessions({ branchId }: { branchId: number }) {
  const rooms = useRemoteQuery(managerClassApi.rooms, branchId)
  return (
    <>
      {Boolean(rooms.error) && (
        <Alert
          type="warning"
          title="Chưa tải được danh sách phòng."
          action={<Button onClick={rooms.reload}>Thử lại</Button>}
        />
      )}
      <BranchSessions branchId={branchId} rooms={rooms.data ?? []} canEditAttendance={false} />
    </>
  )
}
