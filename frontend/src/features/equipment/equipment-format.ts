import { formatInvoiceDate } from '../invoices/invoice-format'
import type { EquipmentStatus, MaintenanceStatus } from './types/equipment'

export const equipmentStatus = {
  GOOD: { label: 'Tốt', color: 'green' },
  BROKEN: { label: 'Hỏng', color: 'red' },
  MAINTENANCE: { label: 'Đang bảo trì', color: 'blue' },
  RETIRED: { label: 'Đã thanh lý', color: 'default' },
} satisfies Record<EquipmentStatus, { label: string; color: string }>

export const maintenanceStatus = {
  REPORTED: { label: 'Đã báo hỏng', color: 'red' },
  SCHEDULED: { label: 'Đã hẹn', color: 'gold' },
  IN_PROGRESS: { label: 'Đang sửa', color: 'blue' },
  DONE: { label: 'Đã hoàn tất', color: 'green' },
} satisfies Record<MaintenanceStatus, { label: string; color: string }>

export function equipmentDate(value: string | null) {
  return value ? formatInvoiceDate(value) : '—'
}
