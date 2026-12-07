import type { PageQuery } from '../../../services/list-types'

export interface AuditLogDates {
  fromDate: string
  toDate: string
}

export interface AuditLogFilter extends AuditLogDates {
  userId?: number
  branchId?: number
  entity?: string
  action?: string
}

export type AuditLogQuery = AuditLogFilter & PageQuery

export interface AuditActor {
  userId: number
  name: string
  role: string
}

interface AuditLogEntry {
  id: number
  createdAt: string
  userId: number | null
  actorName: string | null
  actorRole: string | null
  branchId: number | null
  branchName: string | null
  action: string
  entity: string
  entityId: number | null
}

export interface AuditLogSummary extends AuditLogEntry {
  changedFields: string[]
}

export type AuditValue = string | number | boolean | null | AuditValue[] | AuditValues

export interface AuditValues {
  [key: string]: AuditValue
}

export interface AuditLogDetail extends AuditLogEntry {
  oldValue: AuditValues | null
  newValue: AuditValues | null
  ip: string | null
}
