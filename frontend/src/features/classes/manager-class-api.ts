import { http } from '../../services/http'
import type { PageResponse, Status } from '../../services/list-types'
import type { CalendarFilter, CalendarSession } from './class-api'

export interface ManagementSession extends CalendarSession {
  capacity: number
  occupied: number
}

export interface ClassTypeOption {
  id: number
  name: string
  status: Status
}
export interface RoomOption {
  id: number
  branchId: number
  name: string
  capacity: number
  status: Status | 'MAINTENANCE'
}
export interface TrainerOption {
  id: number
  fullName: string
  branchId: number
}
export interface ScheduleInput {
  classTypeId: number
  trainerId: number
  roomId: number
  dayOfWeek: number
  startTime: string
  endTime: string
  capacity: number
  validFrom: string
  validTo: string | null
}
export interface ClassSchedule extends ScheduleInput {
  id: number
  branchId: number
  status: Status
}

export const managerClassApi = {
  // Lịch của màn quản lý có cả buổi COMPLETED để mở điểm danh và sĩ số; lịch công khai không trả các trường này.
  sessions: async (params: CalendarFilter) =>
    (await http.get<ManagementSession[]>('/class-sessions', { params })).data,
  schedules: async (page: number) =>
    (
      await http.get<PageResponse<ClassSchedule>>('/class-schedules', {
        params: { page, size: 20 },
      })
    ).data,
  createSchedule: async (input: ScheduleInput) => {
    await http.post('/class-schedules', input)
  },
  updateSchedule: async (id: number, input: ScheduleInput) => {
    await http.put(`/class-schedules/${id}`, input)
  },
  deactivateSchedule: async (id: number) => {
    await http.put(`/class-schedules/${id}/deactivate`)
  },
  classTypes: async () => (await http.get<ClassTypeOption[]>('/class-types')).data,
  // Chủ chuỗi lọc theo branchId; nhân viên chi nhánh luôn nhận dữ liệu chi nhánh mình.
  rooms: async (branchId?: number) =>
    (await http.get<RoomOption[]>('/rooms', { params: { branchId, includeInactive: true } })).data,
  trainers: async () => (await http.get<TrainerOption[]>('/trainers')).data,
  changeTime: async (sessionId: number, startAt: string, endAt: string) => {
    await http.put(`/class-sessions/${sessionId}/time`, { startAt, endAt })
  },
  changeRoom: async (sessionId: number, roomId: number) => {
    await http.put(`/class-sessions/${sessionId}/room`, { roomId })
  },
  changeCapacity: async (sessionId: number, capacity: number) => {
    await http.put(`/class-sessions/${sessionId}/capacity`, { capacity })
  },
  cancelSession: async (sessionId: number) => {
    await http.put(`/class-sessions/${sessionId}/cancel`)
  },
  unlockBooking: async (memberId: number) => {
    await http.delete(`/members/${memberId}/class-booking-lock`)
  },
}
