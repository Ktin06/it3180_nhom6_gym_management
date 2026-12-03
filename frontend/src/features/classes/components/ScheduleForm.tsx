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

function toInput(draft: Draft): ScheduleInput | string {
  const { classTypeId, trainerId, roomId, dayOfWeek, startTime, endTime, capacity, validFrom } =
    draft
  if (!classTypeId || !trainerId || !roomId || !dayOfWeek || !startTime || !endTime || !validFrom)
    return 'Vui lòng điền đủ loại lớp, thứ, giờ, phòng, huấn luyện viên và ngày hiệu lực.'
  if (!capacity || !Number.isInteger(capacity) || capacity < 1)
    return 'Sức chứa phải là số nguyên lớn hơn 0.'
  if (endTime <= startTime) return 'Giờ kết thúc phải sau giờ bắt đầu.'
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
  pending,
  onSubmit,
  onCancel,
}: {
  schedule?: ClassSchedule
  options: ScheduleOptions
  pending: boolean
  onSubmit: (input: ScheduleInput) => void
  onCancel: () => void
}) {
  const [draft, setDraft] = useState<Draft>(() =>
    schedule
      ? {
          ...schedule,
          startTime: schedule.startTime.slice(0, 5),
          endTime: schedule.endTime.slice(0, 5),
        }
      : {},
  )
  const [error, setError] = useState('')
  const set = (change: Draft) => setDraft((current) => ({ ...current, ...change }))

  function submit(event: FormEvent) {
    event.preventDefault()
    const input = toInput(draft)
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
          value={draft.startTime ?? ''}
          onChange={(e) => set({ startTime: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Giờ kết thúc
        <Input
          type="time"
          size="large"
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
          value={draft.validFrom ?? ''}
          onChange={(e) => set({ validFrom: e.target.value })}
        />
      </label>
      <label className="class-calendar-field">
        Đến ngày (có thể bỏ trống)
        <Input
          type="date"
          size="large"
          value={draft.validTo ?? ''}
          onChange={(e) => set({ validTo: e.target.value })}
        />
      </label>
      <Button type="primary" htmlType="submit" size="large" loading={pending}>
        Lưu lịch
      </Button>
      <Button size="large" onClick={onCancel} disabled={pending}>
        Đóng
      </Button>
      {error && <Alert className="class-calendar-filter-error" type="error" title={error} />}
    </form>
  )
}
