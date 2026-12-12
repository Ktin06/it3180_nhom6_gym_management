import { http } from '../../../services/http'
import type { PageQuery, PageResponse } from '../../../services/list-types'
import type {
  Equipment,
  EquipmentInput,
  EquipmentQuery,
  MaintenanceLog,
  MaintenanceQuery,
  Room,
} from '../types/equipment'

export const equipmentApi = {
  async rooms(params: { branchId?: number; includeInactive?: boolean }) {
    return (await http.get<Room[]>('/rooms', { params })).data
  },
  async list(params: EquipmentQuery) {
    return (await http.get<PageResponse<Equipment>>('/equipment', { params })).data
  },
  async create(input: EquipmentInput & { branchId?: number }) {
    return (await http.post<Equipment>('/equipment', input)).data
  },
  async update(id: number, input: EquipmentInput) {
    return (await http.put<Equipment>(`/equipment/${id}`, input)).data
  },
  async retire(id: number) {
    return (await http.post<Equipment>(`/equipment/${id}/retire`)).data
  },
  async report(id: number, issue: string) {
    return (await http.post<MaintenanceLog>(`/equipment/${id}/breakdowns`, { issue })).data
  },
  async plan(id: number, issue: string, scheduledDate: string) {
    return (
      await http.post<MaintenanceLog>(`/equipment/${id}/maintenance-logs`, { issue, scheduledDate })
    ).data
  },
  async history(id: number, params: PageQuery) {
    return (
      await http.get<PageResponse<MaintenanceLog>>(`/equipment/${id}/maintenance-logs`, { params })
    ).data
  },
  async maintenance(params: MaintenanceQuery) {
    return (await http.get<PageResponse<MaintenanceLog>>('/maintenance-logs', { params })).data
  },
  async schedule(id: number, scheduledDate: string) {
    return (await http.post<MaintenanceLog>(`/maintenance-logs/${id}/schedule`, { scheduledDate }))
      .data
  },
  async start(id: number) {
    return (await http.post<MaintenanceLog>(`/maintenance-logs/${id}/start`)).data
  },
  async complete(
    id: number,
    input: { completedDate: string; cost: number | null; falseAlarm?: boolean },
  ) {
    return (await http.post<MaintenanceLog>(`/maintenance-logs/${id}/complete`, input)).data
  },
}
