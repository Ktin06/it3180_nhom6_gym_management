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

export interface ScheduleOptions {
  classTypes: ClassTypeOption[]
  rooms: RoomOption[]
  trainers: TrainerOption[]
}

type Draft = Partial<ScheduleInput>

/** Giờ hiện trên ô nhập: HH:mm. */
const clock = (time: string) => time.slice(0, 5)
/** Đưa về HH:mm:ss để so sánh hai giờ viết khác dạng. */
const withSeconds = (time: string) => (time.length === 5 ? `${time}:00` : time)
/** Ô giờ không sửa thì gửi lại đúng chuỗi API đã trả (giữ phần giây); ô đã sửa thì gửi giờ vừa nhập. */
const sentTime = (typed: string | undefined, original: string | undefined) =>
  typed !== undefined && original !== undefined && typed === clock(original) ? original : typed

function toInput(draft: Draft, schedule: ClassSchedule | undefined): ScheduleInput | string {
  const { classTypeId, trainerId, roomId, dayOfWeek, capacity, validFrom } = draft
  const startTime = sentTime(draft.startTime, schedule?.startTime)
  const endTime = sentTime(draft.endTime, schedule?.endTime)
  if (!classTypeId || !trainerId || !roomId || !dayOfWeek || !startTime || !endTime || !validFrom)
    return 'Vui lòng điền đủ loại lớp, thứ, giờ, phòng, huấn luyện viên và ngày hiệu lực.'
  if (!capacity || !Number.isInteger(capacity) || capacity < 1)
    return 'Sức chứa phải là số nguyên lớn hơn 0.'
  if (withSeconds(endTime) <= withSeconds(startTime)) return 'Giờ kết thúc phải sau giờ bắt đầu.'
  const validTo = draft.validTo || null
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
  const [draft, setDraft] = useState<Draft>(() =>
    schedule
      ? { ...schedule, startTime: clock(schedule.startTime), endTime: clock(schedule.endTime) }
      : {},
  )
  const [error, setError] = useState('')
  // Đang gửi thì form giữ đúng nội dung đã gửi, kể cả khi một sự kiện nhập vẫn lọt tới ô đã khóa.
  const set = (change: Draft) => {
    if (!saving) setDraft((current) => ({ ...current, ...change }))
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    const input = toInput(draft, schedule)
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
            value={draft[field.key]}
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
          value={draft.startTime ?? ''}
          onChange={(e) => set({ startTime: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Giờ kết thúc
        <Input
          type="time"
          size="large"
          disabled={saving}
          value={draft.endTime ?? ''}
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
          value={draft.capacity ?? ''}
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
          value={draft.validFrom ?? ''}
          onChange={(e) => set({ validFrom: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Đến ngày (có thể bỏ trống)
        <Input
          type="date"
          size="large"
          disabled={saving}
          value={draft.validTo ?? ''}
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
