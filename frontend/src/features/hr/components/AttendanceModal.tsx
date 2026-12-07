import { Alert, Button, Input, Modal, Radio, Typography } from 'antd'
import { useState, type FormEvent } from 'react'
import '../../classes/class-calendar.css'
import '../hr.css'
import { savedClock, shiftName } from '../hr-format'
import type { AttendanceInput, AttendanceStatus, Shift } from '../types/hr'

const STATUS_OPTIONS: { value: AttendanceStatus; label: string }[] = [
  { value: 'ON_TIME', label: 'Đúng giờ' },
  { value: 'LATE', label: 'Đi muộn' },
  { value: 'EARLY_LEAVE', label: 'Về sớm' },
  { value: 'ABSENT', label: 'Vắng' },
]

/** Giờ chỉ có nghĩa với một trạng thái: đi muộn có giờ vào, về sớm có giờ ra. */
const TIME_FIELDS = {
  LATE: { label: 'Giờ vào thực tế', saved: 'checkInAt' },
  EARLY_LEAVE: { label: 'Giờ ra thực tế', saved: 'checkOutAt' },
} as const

export function AttendanceModal({
  shift,
  saving,
  blocked,
  serverError,
  onSubmit,
  onClose,
}: {
  shift: Shift
  saving: boolean
  blocked: boolean
  serverError?: string
  onSubmit: (input: AttendanceInput) => void
  onClose: () => void
}) {
  const [edits, setEdits] = useState<{
    status?: AttendanceStatus
    LATE?: string
    EARLY_LEAVE?: string
  }>({})
  const [error, setError] = useState('')
  const recorded = shift.attendance.status
  const status = edits.status ?? (recorded === 'NOT_STARTED' ? 'ON_TIME' : recorded)
  const field = status === 'LATE' || status === 'EARLY_LEAVE' ? TIME_FIELDS[status] : undefined
  const time =
    status === 'LATE' || status === 'EARLY_LEAVE'
      ? (edits[status] ?? savedClock(shift.attendance[TIME_FIELDS[status].saved]))
      : ''

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    if (field && (!time || time <= shift.startTime || time >= shift.endTime)) {
      setError(`${field.label} phải sau giờ bắt đầu và trước giờ kết thúc ca.`)
      return
    }
    setError('')
    onSubmit({
      status,
      checkInTime: status === 'LATE' ? time : null,
      checkOutTime: status === 'EARLY_LEAVE' ? time : null,
    })
  }

  const shownError = error || serverError
  return (
    <Modal open title="Chấm công" footer={null} onCancel={onClose}>
      <form className="hr-form" onSubmit={submit} noValidate>
        <Typography.Text>{shiftName(shift.staffName, shift)}</Typography.Text>
        <Radio.Group
          aria-label="Trạng thái chấm công"
          disabled={saving}
          value={status}
          options={STATUS_OPTIONS}
          onChange={(e) => {
            setError('')
            setEdits((previous) => ({ ...previous, status: e.target.value as AttendanceStatus }))
          }}
        />
        {field && (
          <label className="class-calendar-field" key={status}>
            {field.label}
            <Input
              type="time"
              size="large"
              disabled={saving}
              value={time.slice(0, 5)}
              onChange={(e) => {
                if (!saving) setEdits((previous) => ({ ...previous, [status]: e.target.value }))
              }}
            />
          </label>
        )}
        {shownError && <Alert type="error" title={shownError} />}
        <Button type="primary" htmlType="submit" loading={saving} disabled={blocked && !saving}>
          Lưu chấm công
        </Button>
        <Button onClick={onClose}>Quay lại</Button>
      </form>
    </Modal>
  )
}
