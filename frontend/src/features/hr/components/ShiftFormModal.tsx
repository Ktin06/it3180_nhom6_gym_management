import { Alert, Button, Input, Modal, Select } from 'antd'
import { useState, type FormEvent } from 'react'
import { INVALID_DATE_TEXT, isIsoDate } from '../../../services/time-text'
import { classNow } from '../../classes/class-time'
import '../../classes/class-calendar.css'
import '../hr.css'
import { STAFF_ROLE_LABELS } from '../hr-format'
import type { Shift, ShiftInput, StaffMember } from '../types/hr'

function toInput(values: Partial<ShiftInput>, shift: Shift | undefined): ShiftInput | string {
  const { staffId, date, startTime, endTime } = values
  if (!staffId || !date || !startTime || !endTime)
    return 'Vui lòng chọn đủ nhân viên, ngày, giờ bắt đầu và giờ kết thúc.'
  if (!isIsoDate(date)) return INVALID_DATE_TEXT
  if (endTime <= startTime) return 'Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày.'
  // Xét lại ngay lúc bấm: ca có thể đã tới giờ trong lúc form đang mở.
  const now = classNow().getTime()
  if (shift && Date.parse(shift.startAt) <= now) return 'Ca đã bắt đầu, không sửa hoặc bỏ được.'
  if (Date.parse(`${date}T${startTime}:00+07:00`) <= now) return 'Chỉ xếp ca chưa bắt đầu.'
  return { staffId, date, startTime, endTime }
}

export function ShiftFormModal({
  shift,
  staff,
  saving,
  blocked,
  serverError,
  onSubmit,
  onClose,
}: {
  /** Bản mới nhất của ca đang sửa; không có thì là xếp ca mới. */
  shift?: Shift
  staff: StaffMember[]
  saving: boolean
  blocked: boolean
  serverError?: string
  onSubmit: (input: ShiftInput) => void
  onClose: () => void
}) {
  // Ô chưa sửa theo bản mới nhất của ca; ô đã sửa giữ đúng điều đã gõ.
  const [edits, setEdits] = useState<Partial<ShiftInput>>({})
  const [error, setError] = useState('')
  const value = <K extends keyof ShiftInput>(key: K): ShiftInput[K] | undefined =>
    key in edits ? edits[key] : shift?.[key]
  const set = (change: Partial<ShiftInput>) => {
    if (!saving) setEdits((previous) => ({ ...previous, ...change }))
  }

  const options = staff.map((member) => ({
    value: member.id,
    label: `${member.fullName} · ${STAFF_ROLE_LABELS[member.role]}`,
  }))
  if (shift && !staff.some((member) => member.id === shift.staffId))
    options.push({ value: shift.staffId, label: shift.staffName })

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    const input = toInput(
      {
        staffId: value('staffId'),
        date: value('date'),
        startTime: value('startTime'),
        endTime: value('endTime'),
      },
      shift,
    )
    if (typeof input === 'string') {
      setError(input)
      return
    }
    setError('')
    onSubmit(input)
  }

  const shownError = error || serverError
  return (
    <Modal open title={shift ? 'Sửa ca' : 'Xếp ca'} footer={null} onCancel={onClose}>
      <form className="hr-form" onSubmit={submit} noValidate>
        <div className="class-calendar-field">
          <label htmlFor="shift-staff">Nhân viên</label>
          <Select
            id="shift-staff"
            size="large"
            disabled={saving}
            value={value('staffId')}
            options={options}
            onChange={(staffId: number) => set({ staffId })}
          />
        </div>
        <label className="class-calendar-field">
          Ngày
          <Input
            type="date"
            size="large"
            disabled={saving}
            value={value('date') ?? ''}
            onChange={(e) => set({ date: e.target.value })}
          />
        </label>
        <label className="class-calendar-field">
          Giờ bắt đầu
          <Input
            type="time"
            size="large"
            disabled={saving}
            value={value('startTime') ?? ''}
            onChange={(e) => set({ startTime: e.target.value })}
          />
        </label>
        <label className="class-calendar-field">
          Giờ kết thúc
          <Input
            type="time"
            size="large"
            disabled={saving}
            value={value('endTime') ?? ''}
            onChange={(e) => set({ endTime: e.target.value })}
          />
        </label>
        {shownError && <Alert type="error" title={shownError} />}
        <Button type="primary" htmlType="submit" loading={saving} disabled={blocked && !saving}>
          Lưu ca
        </Button>
        <Button onClick={onClose}>Quay lại</Button>
      </form>
    </Modal>
  )
}
