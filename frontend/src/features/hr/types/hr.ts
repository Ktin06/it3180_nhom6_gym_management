/** Kiểu dữ liệu theo specs/013-f13-nhan-su-luong/contracts/api.md, API 1–12. */

export type StaffRole = 'BRANCH_MANAGER' | 'RECEPTIONIST' | 'TRAINER'

export type AttendanceStatus = 'ON_TIME' | 'LATE' | 'EARLY_LEAVE' | 'ABSENT'

export interface ShiftAttendance {
  /** `NOT_STARTED` chỉ có ở phản hồi: ca chưa bắt đầu, không lưu trong CSDL. */
  status: AttendanceStatus | 'NOT_STARTED'
  checkInAt: string | null
  checkOutAt: string | null
}

export interface Shift {
  id: number
  staffId: number
  staffCode: string
  staffName: string
  role: StaffRole
  /** Ngày và giờ Việt Nam: `YYYY-MM-DD`, `HH:mm`. */
  date: string
  startTime: string
  endTime: string
  startAt: string
  endAt: string
  attendance: ShiftAttendance
  started: boolean
}

export interface HrBranch {
  id: number
  name: string
}

export interface ShiftList {
  branch: HrBranch
  from: string
  to: string
  shifts: Shift[]
}

export interface MyShiftList {
  from: string
  to: string
  shifts: Shift[]
}

export interface DateRangeQuery {
  from: string
  to: string
}

export interface ShiftListQuery extends DateRangeQuery {
  staffId?: number
  /** Chủ chuỗi bắt buộc gửi; quản lý để trống. */
  branchId?: number
}

export interface ShiftInput {
  staffId: number
  date: string
  startTime: string
  endTime: string
}

export interface AttendanceInput {
  status: AttendanceStatus
  checkInTime: string | null
  checkOutTime: string | null
}

export interface StaffMember {
  id: number
  staffCode: string
  fullName: string
  role: StaffRole
  phone: string | null
  baseSalary: number
  commissionPercent: number | null
  canEditSalary: boolean
}

export interface StaffList {
  branch: HrBranch
  staff: StaffMember[]
}

export interface SalaryInput {
  baseSalary: number
  commissionPercent: number | null
}

export type PayrollStatus = 'DRAFT' | 'CONFIRMED' | 'PAID'

export interface PayrollRow {
  payrollId: number
  staffId: number
  staffCode: string
  fullName: string
  role: StaffRole
  /** Các số đếm tính lúc xem; bốn cột tiền là số đã lưu của bảng lương. */
  scheduledShifts: number
  absentShifts: number
  lateShifts: number
  earlyLeaveShifts: number
  ptSessionsDone: number
  baseAmount: number
  commissionAmount: number
  deduction: number
  total: number
  status: PayrollStatus
}

export type PayrollTotals = Pick<
  PayrollRow,
  'baseAmount' | 'commissionAmount' | 'deduction' | 'total'
>

export interface PayrollSheet {
  branch: HrBranch
  /** `YYYY-MM`. */
  month: string
  /** `null` khi tháng chưa tính. */
  status: PayrollStatus | null
  rows: PayrollRow[]
  totals: PayrollTotals
}

export interface PayrollQuery {
  month: string
  /** Chủ chuỗi bắt buộc gửi; quản lý để trống. */
  branchId?: number
}
