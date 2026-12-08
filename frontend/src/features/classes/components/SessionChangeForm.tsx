import { Alert, Button, Input, Select } from 'antd'
import { useState, type FormEvent } from 'react'
import type { CalendarSession } from '../class-api'
import { classClock, classDateKey } from '../class-time'
import { INVALID_DATE_TEXT, isIsoDate } from '../../../services/time-text'
import { managerClassApi, type RoomOption } from '../manager-class-api'
import {
  changeTitles,
  dayDiff,
  sessionInstant,
  shiftDate,
  type SessionChange,
} from '../session-change'

/** Những ô giờ mà người dùng đã gõ. Ô không có ở đây thì theo buổi mới nhất; ô có ở đây thì giữ đúng điều đã gõ. */
interface TimeEdits {
  date?: string
  start?: string
  endDate?: string
  end?: string
}

export function SessionChangeForm({
  session,
  kind,
  rooms,
  saving,
  blocked,
  onSubmit,
  onCancel,
}: {
  session: CalendarSession
  kind: SessionChange
  rooms: RoomOption[]
  /** Chính form này đang gửi: khóa ô nhập để nội dung gõ thêm không bị mất khi form đóng. */
  saving: boolean
  /** Chưa gửi được lúc này: thao tác khác đang chờ, hoặc buổi đang chờ danh sách mới. */
  blocked: boolean
  onSubmit: (action: () => Promise<void>, success: string) => void
  onCancel: () => void
}) {
  // Ô nào người dùng chưa gõ vào thì hiện và gửi giá trị mới nhất của buổi (danh sách tải lại sau khi form mở có thể đã
  // đổi giờ buổi); ô đã gõ thì giữ đúng điều đã gõ. Điều người dùng thấy trên form luôn là điều sẽ được gửi.
  const [edits, setEdits] = useState<TimeEdits>({})
  const [roomId, setRoomId] = useState<number>()
  const [capacity, setCapacity] = useState('')
  const [error, setError] = useState('')

  const latestDay = classDateKey(session.startAt)
  const date = edits.date ?? latestDay
  const start = edits.start ?? classClock(session.startAt)
  // Ngày kết thúc chưa gõ thì đi theo ngày bắt đầu, nên đổi ngày thì buổi qua nửa đêm vẫn kết thúc vào hôm sau.
  const dayGap = dayDiff(latestDay, classDateKey(session.endAt))
  const endDate = edits.endDate ?? shiftDate(isIsoDate(date) ? date : latestDay, dayGap)
  const end = edits.end ?? classClock(session.endAt)

  /** Đang gửi thì form giữ đúng nội dung đã gửi, kể cả khi một sự kiện nhập vẫn lọt tới ô đã khóa. */
  const unlessSaving =
    <T,>(change: (value: T) => void) =>
    (value: T) => {
      if (!saving) change(value)
    }
  const edit = (field: keyof TimeEdits) =>
    unlessSaving((value: string) => setEdits((current) => ({ ...current, [field]: value })))

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    setError('')
    if (kind === 'time') {
      const invalid = 'Chọn ngày và giờ; giờ kết thúc phải sau giờ bắt đầu.'
      if (!date || !start || !endDate || !end) {
        setError(invalid)
        return
      }
      if (!isIsoDate(date) || !isIsoDate(endDate)) {
        setError(INVALID_DATE_TEXT)
        return
      }
      const startAt = sessionInstant(session.startAt, date, edits.start)
      const endAt = sessionInstant(session.endAt, endDate, edits.end)
      if (endAt.at <= startAt.at) {
        setError(invalid)
        return
      }
      onSubmit(
        () => managerClassApi.changeTime(session.id, startAt.text, endAt.text),
        'Đã đổi giờ buổi học, chỗ đã đặt được giữ.',
      )
    } else if (kind === 'room') {
      if (!roomId) {
        setError('Chọn phòng mới.')
        return
      }
      onSubmit(
        () => managerClassApi.changeRoom(session.id, roomId),
        'Đã đổi phòng, chỗ đã đặt được giữ.',
      )
    } else {
      const value = Number(capacity)
      if (!Number.isInteger(value) || value < 1) {
        setError('Sức chứa phải là số nguyên lớn hơn 0.')
        return
      }
      onSubmit(() => managerClassApi.changeCapacity(session.id, value), 'Đã sửa sức chứa.')
    }
  }

  return (
    <form
      className="class-calendar-filters"
      aria-label={changeTitles[kind]}
      onSubmit={submit}
      noValidate
    >
      {kind === 'time' && (
        <>
          <label className="class-calendar-field">
            Ngày mới
            <Input
              type="date"
              disabled={saving}
              value={date}
              onChange={(e) => edit('date')(e.target.value)}
            />
          </label>
          <label className="class-calendar-field">
            Bắt đầu
            <Input
              type="time"
              disabled={saving}
              value={start}
              onChange={(e) => edit('start')(e.target.value)}
            />
          </label>
          <label className="class-calendar-field">
            Ngày kết thúc
            <Input
              type="date"
              disabled={saving}
              value={endDate}
              onChange={(e) => edit('endDate')(e.target.value)}
            />
          </label>
          <label className="class-calendar-field">
            Kết thúc
            <Input
              type="time"
              disabled={saving}
              value={end}
              onChange={(e) => edit('end')(e.target.value)}
            />
          </label>
        </>
      )}
      {kind === 'room' && (
        <div className="class-calendar-field">
          <label htmlFor={`room-${session.id}`}>Phòng mới</label>
          <Select
            id={`room-${session.id}`}
            disabled={saving}
            value={roomId}
            onChange={unlessSaving(setRoomId)}
            options={rooms
              .filter((room) => room.status === 'ACTIVE' && room.name !== session.roomName)
              .map((room) => ({ value: room.id, label: `${room.name} (${room.capacity} chỗ)` }))}
          />
        </div>
      )}
      {kind === 'capacity' && (
        <label className="class-calendar-field">
          Sức chứa mới
          <Input
            type="number"
            min={1}
            disabled={saving}
            value={capacity}
            onChange={(e) => unlessSaving(setCapacity)(e.target.value)}
          />
        </label>
      )}
      <Button type="primary" htmlType="submit" loading={saving} disabled={blocked && !saving}>
        Lưu thay đổi
      </Button>
      <Button onClick={onCancel} disabled={saving}>
        Đóng
      </Button>
      {error && <Alert className="class-calendar-filter-error" type="error" title={error} />}
    </form>
  )
}
