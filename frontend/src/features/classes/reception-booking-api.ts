import axios from 'axios'
import { searchStaffMembers } from '../../components/staff-member-search'
import { errorMessage } from '../../services/api-error'
import { http } from '../../services/http'
import type { MemberSummary } from '../members/types/member'
import { classApi, type BranchOption, type CalendarFilter, type CalendarSession } from './class-api'

export interface ClassBookingDto {
  id: number
  classSessionId: number
  memberId: number
  createdBy: number
  status: 'BOOKED' | 'CANCELLED' | 'ATTENDED' | 'NO_SHOW'
  bookedAt: string
  cancelledAt: string | null
  cancelReason: string | null
  isLateCancel: boolean | null
  bookingLockedUntil: string | null
}

export interface ReceptionBookingGateway {
  branches(): Promise<BranchOption[]>
  upcomingSessions(filter: CalendarFilter): Promise<CalendarSession[]>
  searchMembers(keyword: string): Promise<MemberSummary[]>
  bookForMember(sessionId: number, memberId: number): Promise<ClassBookingDto>
  bookingDetail(bookingId: number): Promise<ClassBookingDto>
  cancelBooking(bookingId: number): Promise<ClassBookingDto>
}

/** Ưu tiên câu `detail` từ ProblemDetail của backend cho lỗi nghiệp vụ F8. */
export function receptionBookingErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const detail = (error.response?.data as { detail?: unknown } | undefined)?.detail
    if (typeof detail === 'string' && detail.trim()) {
      return detail
    }
  }
  return errorMessage(error)
}

export const receptionBookingApi: ReceptionBookingGateway = {
  branches: () => classApi.branches(),

  upcomingSessions: (filter) => classApi.publicCalendar(filter),

  searchMembers: searchStaffMembers,

  bookForMember: async (sessionId, memberId) =>
    (await http.post<ClassBookingDto>(`/class-sessions/${sessionId}/bookings`, { memberId })).data,

  bookingDetail: async (bookingId) =>
    (await http.get<ClassBookingDto>(`/class-bookings/${bookingId}`)).data,

  cancelBooking: async (bookingId) =>
    (await http.put<ClassBookingDto>(`/class-bookings/${bookingId}/cancel`)).data,
}
