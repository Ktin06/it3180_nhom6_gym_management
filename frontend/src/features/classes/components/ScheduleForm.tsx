import { Alert, Button, Input, Select } from 'antd'
import { useState, type FormEvent } from 'react'
import type {
  ClassSchedule,
  ClassTypeOption,
  RoomOption,
  ScheduleInput,
  TrainerOption,
} from '../manager-class-api'
import { dayOptions } from '../schedule-days'
import { INVALID_DATE_TEXT, isIsoDate } from '../../../services/time-text'

export interface ScheduleOptions {
  classTypes: ClassTypeOption[]
  rooms: RoomOption[]
  trainers: TrainerOption[]
}

/** Những ô mà người dùng đã gõ. Ô không có ở đây thì theo lịch mới nhất; ô có ở đây thì giữ đúng điều đã gõ. */
type Edits = Partial<ScheduleInput>

/** Giờ hiện trên ô nhập: HH:mm. */
const clock = (time: string) => time.slice(0, 5)
/** Đưa về HH:mm:ss để so sánh hai giờ viết khác dạng. */
const withSeconds = (time: string) => (time.length === 5 ? `${time}:00` : time)

/**
 * Giá trị của một ô: điều người dùng đã gõ nếu họ đã sửa ô đó (kể cả khi họ xóa trắng), không thì giá trị mới nhất
 * của lịch. Ô giờ chưa sửa là chuỗi API đã trả, giữ nguyên phần giây; ô giờ đã sửa là giờ vừa gõ.
 */
function current<K extends keyof ScheduleInput>(
  key: K,
  edits: Edits,
  schedule: ClassSchedule | undefined,
): ScheduleInput[K] | undefined {
  return key in edits ? edits[key] : schedule?.[key]
}

function toInput(edits: Edits, schedule: ClassSchedule | undefined): ScheduleInput | string {
  const classTypeId = current('classTypeId', edits, schedule)
  const trainerId = current('trainerId', edits, schedule)
  const roomId = current('roomId', edits, schedule)
  const dayOfWeek = current('dayOfWeek', edits, schedule)
  const startTime = current('startTime', edits, schedule)
  const endTime = current('endTime', edits, schedule)
  const capacity = current('capacity', edits, schedule)
  const validFrom = current('validFrom', edits, schedule)
  const validTo = current('validTo', edits, schedule) || null
  if (!classTypeId || !trainerId || !roomId || !dayOfWeek || !startTime || !endTime || !validFrom)
    return 'Vui lòng điền đủ loại lớp, thứ, giờ, phòng, huấn luyện viên và ngày hiệu lực.'
  if (!capacity || !Number.isInteger(capacity) || capacity < 1)
    return 'Sức chứa phải là số nguyên lớn hơn 0.'
  if (!isIsoDate(validFrom) || (validTo && !isIsoDate(validTo))) return INVALID_DATE_TEXT
  if (withSeconds(endTime) <= withSeconds(startTime)) return 'Giờ kết thúc phải sau giờ bắt đầu.'
  if (validTo && validTo < validFrom) return 'Ngày kết thúc không được trước ngày hiệu lực.'
  return {
    classTypeId,
    trainerId,
    roomId,
    dayOfWeek,
    startTime,
    endTime,
    capacity,
    validFrom,
    validTo,
  }
}

export function ScheduleForm({
  schedule,
  options,
  saving,
  blocked,
  onSubmit,
  onCancel,
}: {
  schedule?: ClassSchedule
  options: ScheduleOptions
  /** Chính form này đang gửi: khóa ô nhập để nội dung gõ thêm không bị mất khi form đóng. */
  saving: boolean
  /** Chưa gửi được lúc này: thao tác khác đang chờ, hoặc lịch đang chờ danh sách mới. */
  blocked: boolean
  onSubmit: (input: ScheduleInput) => void
  onCancel: () => void
}) {
  const [edits, setEdits] = useState<Edits>({})
  const [error, setError] = useState('')
  // Đang gửi thì form giữ đúng nội dung đã gửi, kể cả khi một sự kiện nhập vẫn lọt tới ô đã khóa.
  const set = (change: Edits) => {
    if (!saving) setEdits((previous) => ({ ...previous, ...change }))
  }
  const shown = <K extends keyof ScheduleInput>(key: K) => current(key, edits, schedule)
  /** Ô giờ hiện HH:mm; giờ API trả có giây thì giây chỉ được gửi lại khi người dùng không sửa ô đó. */
  const shownTime = (key: 'startTime' | 'endTime') =>
    key in edits ? edits[key] : schedule && clock(schedule[key])

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    const input = toInput(edits, schedule)
    if (typeof input === 'string') {
      setError(input)
      return
    }
    setError('')
    onSubmit(input)
  }

  const selects = [
    {
      key: 'classTypeId',
      label: 'Tên lớp',
      options: options.classTypes
        .filter((type) => type.status === 'ACTIVE' || type.id === schedule?.classTypeId)
        .map((type) => ({ value: type.id, label: type.name })),
    },
    { key: 'dayOfWeek', label: 'Thứ', options: dayOptions },
    {
      key: 'roomId',
      label: 'Phòng',
      options: options.rooms
        .filter((room) => room.status === 'ACTIVE' || room.id === schedule?.roomId)
        .map((room) => ({ value: room.id, label: `${room.name} (${room.capacity} chỗ)` })),
    },
    {
      key: 'trainerId',
      label: 'Huấn luyện viên',
      options: options.trainers.map((trainer) => ({ value: trainer.id, label: trainer.fullName })),
    },
  ] as const

  return (
    <form
      className="class-calendar-filters"
      aria-label={schedule ? 'Sửa lịch lặp' : 'Tạo lịch lặp'}
      onSubmit={submit}
      noValidate
    >
      {selects.map((field) => (
        <div className="class-calendar-field" key={field.key}>
          <label htmlFor={`schedule-${field.key}`}>{field.label}</label>
          <Select
            id={`schedule-${field.key}`}
            size="large"
            disabled={saving}
            value={shown(field.key)}
            options={[...field.options]}
            onChange={(value: number) => set({ [field.key]: value })}
          />
        </div>
      ))}
      <label className="class-calendar-field">
        Giờ bắt đầu
        <Input
          type="time"
          size="large"
          disabled={saving}
          value={shownTime('startTime') ?? ''}
          onChange={(e) => set({ startTime: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Giờ kết thúc
        <Input
          type="time"
          size="large"
          disabled={saving}
          value={shownTime('endTime') ?? ''}
          onChange={(e) => set({ endTime: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Sức chứa
        <Input
          type="number"
          min={1}
          size="large"
          disabled={saving}
          value={shown('capacity') ?? ''}
          onChange={(e) =>
            set({ capacity: e.target.value === '' ? undefined : Number(e.target.value) })
          }
        />
      </label>
      <label className="class-calendar-field">
        Hiệu lực từ
        <Input
          type="date"
          size="large"
          disabled={saving}
          value={shown('validFrom') ?? ''}
          onChange={(e) => set({ validFrom: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Đến ngày (có thể bỏ trống)
        <Input
          type="date"
          size="large"
          disabled={saving}
          value={shown('validTo') ?? ''}
          onChange={(e) => set({ validTo: e.target.value })}
        />
      </label>
      <Button
        type="primary"
        htmlType="submit"
        size="large"
        loading={saving}
        disabled={blocked && !saving}
      >
        Lưu lịch
      </Button>
      <Button size="large" onClick={onCancel} disabled={saving}>
        Đóng
      </Button>
      {error && <Alert className="class-calendar-filter-error" type="error" title={error} />}
    </form>
  )
}
