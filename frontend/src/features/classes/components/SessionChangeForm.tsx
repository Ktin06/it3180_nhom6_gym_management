import { Alert, Button, Input, Select } from 'antd'
import { useState, type FormEvent } from 'react'
import type { CalendarSession } from '../class-api'
import { classClock, classDateKey } from '../class-time'
import { managerClassApi, type RoomOption } from '../manager-class-api'
import { changeTitles, type SessionChange } from '../session-change'

/** Giờ nhập trên form là giờ Việt Nam (UTC+7, không đổi mùa). */
const vnInstant = (date: string, time: string) => `${date}T${time}:00+07:00`

export function SessionChangeForm({
  session,
  kind,
  rooms,
  pending,
  onSubmit,
  onCancel,
}: {
  session: CalendarSession
  kind: SessionChange
  rooms: RoomOption[]
  pending: boolean
  onSubmit: (action: () => Promise<void>, success: string) => void
  onCancel: () => void
}) {
  const [date, setDate] = useState(() => classDateKey(session.startAt))
  const [start, setStart] = useState(() => classClock(session.startAt))
  const [end, setEnd] = useState(() => classClock(session.endAt))
  const [roomId, setRoomId] = useState<number>()
  const [capacity, setCapacity] = useState('')
  const [error, setError] = useState('')

  function submit(event: FormEvent) {
    event.preventDefault()
    setError('')
    if (kind === 'time') {
      if (!date || !start || !end || end <= start) {
        setError('Chọn ngày và giờ; giờ kết thúc phải sau giờ bắt đầu.')
        return
      }
      onSubmit(
        () => managerClassApi.changeTime(session.id, vnInstant(date, start), vnInstant(date, end)),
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
            <Input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
          </label>
          <label className="class-calendar-field">
            Bắt đầu
            <Input type="time" value={start} onChange={(e) => setStart(e.target.value)} />
          </label>
          <label className="class-calendar-field">
            Kết thúc
            <Input type="time" value={end} onChange={(e) => setEnd(e.target.value)} />
          </label>
        </>
      )}
      {kind === 'room' && (
        <div className="class-calendar-field">
          <label htmlFor={`room-${session.id}`}>Phòng mới</label>
          <Select
            id={`room-${session.id}`}
            value={roomId}
            onChange={setRoomId}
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
            value={capacity}
            onChange={(e) => setCapacity(e.target.value)}
          />
        </label>
      )}
      <Button type="primary" htmlType="submit" loading={pending}>
        Lưu thay đổi
      </Button>
      <Button onClick={onCancel} disabled={pending}>
        Đóng
      </Button>
      {error && <Alert className="class-calendar-filter-error" type="error" title={error} />}
    </form>
  )
}
