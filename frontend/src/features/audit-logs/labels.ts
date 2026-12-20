import { ROLE_LABELS, type Role } from '../../auth/roles'
import type { AuditValue } from './types/audit-logs'

export const actionLabels = new Map(
  Object.entries({
    CREATE: 'Tạo mới',
    UPDATE: 'Cập nhật',
    DELETE: 'Xóa',
    DEACTIVATE: 'Ngừng hoạt động',
    CANCEL: 'Hủy',
    REFUND: 'Hoàn tiền',
    CONFIRM: 'Xác nhận',
    NO_SHOW: 'Ghi vắng',
    APPROVE: 'Duyệt',
    REJECT: 'Từ chối',
    RETIRE: 'Ngừng sử dụng',
    ACTIVATE: 'Kích hoạt',
    CLASS_BOOKING_LOCK: 'Khóa đặt lớp',
    CLASS_BOOKING_UNLOCK: 'Gỡ khóa đặt lớp',
    CLASS_ATTENDANCE_CORRECT: 'Sửa điểm danh',
    APPLY_PROMOTION: 'Áp mã giảm giá',
    REMOVE_PROMOTION: 'Gỡ mã giảm giá',
    ADJUST_STOCK: 'Điều chỉnh kho',
    EARLY_END: 'Kết thúc sớm',
    COMPLETE: 'Hoàn thành',
  }),
)

export const entityLabels = new Map(
  Object.entries({
    invoices: 'Hóa đơn',
    packages: 'Gói tập',
    members: 'Hội viên',
    class_bookings: 'Chỗ đặt lớp',
    pt_sessions: 'Buổi PT',
    trainer_availabilities: 'Khung giờ rảnh',
    workout_logs: 'Nhật ký tập',
    equipment: 'Thiết bị',
    memberships: 'Gói của hội viên',
    membership_freezes: 'Bảo lưu gói',
    membership_transfers: 'Chuyển nhượng gói',
    staff: 'Nhân viên',
    products: 'Sản phẩm',
    inventories: 'Tồn kho',
    promotions: 'Khuyến mãi',
    branches: 'Chi nhánh',
    shifts: 'Ca làm',
  }),
)

export function auditActionLabel(action: string, entity: string): string {
  if (action === 'DEACTIVATE' && entity === 'packages') return 'Ngừng bán'
  return actionLabels.get(action) ?? action
}

export function auditActorLabel(name: string | null, role: string | null): string {
  if (name === null) return 'Hệ thống'
  if (role === null) return name
  const roleLabel = Object.hasOwn(ROLE_LABELS, role) ? ROLE_LABELS[role as Role] : role
  return `${name} – ${roleLabel}`
}

const auditTime = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Ho_Chi_Minh',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

export function formatAuditTime(timestamp: string): string {
  return auditTime.format(new Date(timestamp)).replace(',', '')
}

const money = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 0 })
const moneyField = /^(price|total|amount|fee|baseSalary|discount|maxDiscount)$|(?:Price|Amount|Total)$/
// Nhận cả dạng ISO (2026-12-25T03:00:00Z) lẫn dạng PostgreSQL ghi khi khóa đặt lớp (2026-12-25 10:00:00+07).
const timestampText = /^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?)(Z|[+-]\d{2}(?::?\d{2})?)$/

export function formatAuditValue(
  field: string,
  value: AuditValue | undefined,
  record?: Record<string, AuditValue>,
): string {
  if (value === undefined || value === null) return '—'
  if (typeof value === 'number' && (moneyField.test(field) || (field === 'value' && record?.type === 'FIXED'))) {
    return money.format(value)
  }
  const parts = typeof value === 'string' ? timestampText.exec(value) : null
  if (parts) {
    const [, date, time, offset] = parts
    const iso = `${date}T${time}${offset.length === 3 ? `${offset}:00` : offset}`
    if (!Number.isNaN(Date.parse(iso))) return formatAuditTime(iso)
  }
  return typeof value === 'string' ? value : JSON.stringify(value, null, 2)
}
