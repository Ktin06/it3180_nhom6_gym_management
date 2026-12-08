import { addIsoDays, vnDateIso } from '../trainer/trainer-time'
import type { AuditLogDates } from './types/audit-logs'

export function resolveAuditDates({
  fromDate,
  toDate,
}: Partial<AuditLogDates> = {}): AuditLogDates {
  const end = toDate || vnDateIso()
  return { fromDate: fromDate || addIsoDays(end, -6), toDate: end }
}

export function auditDateError({ fromDate, toDate }: AuditLogDates): string | undefined {
  if (fromDate > toDate) return 'Ngày kết thúc không được trước ngày bắt đầu.'
  if (toDate > addIsoDays(fromDate, 30)) return 'Khoảng ngày tối đa 31 ngày.'
}
