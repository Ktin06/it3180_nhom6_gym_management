import { http } from '../../../services/http'
import type { PageResponse } from '../../../services/list-types'
import type {
  AuditActor,
  AuditLogDates,
  AuditLogDetail,
  AuditLogQuery,
  AuditLogSummary,
} from '../types/audit-logs'

export const auditLogsApi = {
  async list(params: AuditLogQuery): Promise<PageResponse<AuditLogSummary>> {
    const { data } = await http.get<PageResponse<AuditLogSummary>>('/audit-logs', { params })
    return data
  },

  async actors(params: AuditLogDates): Promise<AuditActor[]> {
    const { data } = await http.get<AuditActor[]>('/audit-logs/actors', { params })
    return data
  },

  async detail(id: number): Promise<AuditLogDetail> {
    const { data } = await http.get<AuditLogDetail>(`/audit-logs/${id}`)
    return data
  },
}
