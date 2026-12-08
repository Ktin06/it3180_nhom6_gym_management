import { displayClock } from '../../services/time-text'
import { classNow } from '../classes/class-time'
import {
  formatVnDate,
  formatVnTime,
  startOfIsoWeek,
  vnDateIso,
  VN_TIME_ZONE,
} from '../trainer/trainer-time'
import type { Shift, ShiftAttendance, StaffRole } from './types/hr'

export const STAFF_ROLE_LABELS: Record<StaffRole, string> = {
  BRANCH_MANAGER: 'Quản lý chi nhánh',
  RECEPTIONIST: 'Lễ tân',
  TRAINER: 'Huấn luyện viên',
}

const amount = new Intl.NumberFormat('vi-VN')
export const money = (value: number) => `${amount.format(value)} đ`

/** Thứ Hai của tuần hiện tại theo giờ Việt Nam. */
export const currentWeekStart = () => startOfIsoWeek(vnDateIso(classNow()))

/** Năm xa nhất cho chọn ở bảng lương, sớm hơn mọi dữ liệu của hệ thống. */
const FIRST_PAYROLL_YEAR = 2020

/** Các tháng đã kết thúc theo giờ Việt Nam, mới nhất trước, dạng `YYYY-MM`. */
export function endedMonths(): string[] {
  const [year, month] = vnDateIso(classNow()).split('-').map(Number)
  return Array.from({ length: (year - FIRST_PAYROLL_YEAR) * 12 + month - 1 }, (_, back) =>
    new Date(Date.UTC(year, month - 2 - back, 1)).toISOString().slice(0, 7),
  )
}

/** `2026-11` → `11/2026`, đúng cách server viết tháng trong câu báo. */
export const monthLabel = (month: string) => `${month.slice(5)}/${month.slice(0, 4)}`

export function attendanceLabel({ status, checkInAt, checkOutAt }: ShiftAttendance): string {
  switch (status) {
    case 'NOT_STARTED':
      return 'Chưa diễn ra'
    case 'ON_TIME':
      return 'Đúng giờ'
    case 'ABSENT':
      return 'Vắng'
    case 'LATE':
      return checkInAt ? `Đi muộn – vào ${formatVnTime(checkInAt)}` : 'Đi muộn'
    case 'EARLY_LEAVE':
      return checkOutAt ? `Về sớm – ra ${formatVnTime(checkOutAt)}` : 'Về sớm'
  }
}

const clockWithSeconds = new Intl.DateTimeFormat('en-GB', {
  timeZone: VN_TIME_ZONE,
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

/** Giờ Việt Nam của một thời điểm đã lưu: `HH:mm`, giữ thêm giây khi giây khác 00 để gửi lại không đổi giá trị. */
export const savedClock = (instant: string | null) =>
  instant ? displayClock(clockWithSeconds.format(new Date(instant))) : ''

/** "Tên · dd/MM/yyyy HH:mm–HH:mm": đủ để một câu báo tự nói nó là của ca nào. */
export const shiftName = (
  staffName: string,
  shift: Pick<Shift, 'date' | 'startTime' | 'endTime'>,
) => `${staffName} · ${formatVnDate(shift.date)} ${shift.startTime}–${shift.endTime}`
