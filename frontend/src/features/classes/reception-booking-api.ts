import axios from 'axios'
import { errorMessage } from '../../services/api-error'
import { http } from '../../services/http'
import type { PageResponse } from '../../services/list-types'
import { checkinsApi } from '../checkins/api/checkins'
import type { MemberSearchResult } from '../checkins/types/checkin'
import { membersApi } from '../members/api/members'
import type { MemberQuery, MemberSummary } from '../members/types/member'
import { classApi, type BranchOption, type CalendarFilter, type CalendarSession } from './class-api'

export interface ReceptionMemberSummary extends Omit<MemberSummary, 'homeBranchId'> {
  homeBranchId: number | null
  isVisitingMember?: boolean
}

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
  searchMembers(keyword: string): Promise<ReceptionMemberSummary[]>
  bookForMember(sessionId: number, memberId: number): Promise<ClassBookingDto>
  bookingDetail(bookingId: number): Promise<ClassBookingDto>
  cancelBooking(bookingId: number): Promise<ClassBookingDto>
}

export interface ReceptionMemberSearchDeps {
  listMembers?: (query: MemberQuery) => Promise<PageResponse<MemberSummary>>
  searchCheckinMember?: (keyword: string) => Promise<MemberSearchResult>
}

function normalizeMemberCode(keyword: string): string | null {
  const compact = keyword.replace(/[\s.-]/g, '').toUpperCase()
  return /^HV\d{6}$/.test(compact) ? compact : null
}

function isNormalizedPhoneLookup(keyword: string): boolean {
  const compact = keyword.replace(/[\s.-]/g, '')
  return /^(?:\+?84|84|0)\d{9}$/.test(compact)
}

/**
 * Tìm hội viên đặt lớp hộ (M-05, F8/F18 AC-F18.7.2-06):
 * ưu tiên danh sách hội viên chi nhánh (`/members`), chuẩn hóa mã HV (bỏ khoảng trắng, dấu chấm/gạch)
 * trước khi gọi `/members` để hội viên cùng chi nhánh không rơi nhầm sang nhánh vãng lai;
 * giữ nguyên từ khóa tìm theo tên và chỉ fallback `/checkins/search-member` với mã HV hoặc SĐT 10 số.
 */
export async function searchReceptionMembers(
  keyword: string,
  deps: ReceptionMemberSearchDeps = {},
): Promise<ReceptionMemberSummary[]> {
  const trimmed = keyword.trim()
  const listMembers = deps.listMembers ?? membersApi.list
  const searchCheckinMember = deps.searchCheckinMember ?? checkinsApi.searchMember

  const normalizedCode = normalizeMemberCode(trimmed)
  const listKeyword = normalizedCode ?? trimmed
  const res = await listMembers({ keyword: listKeyword, page: 0, size: 20 })
  const checkinKeyword = normalizedCode ?? (isNormalizedPhoneLookup(trimmed) ? trimmed : null)
  if (res.content.length > 0 || !checkinKeyword) {
    return res.content
  }

  try {
    const found = await searchCheckinMember(checkinKeyword)
    return [
      {
        id: found.memberId,
        memberCode: found.memberCode,
        fullName: found.fullName,
        phone: found.phone,
        email: null,
        status: found.status,
        homeBranchId: null,
        hasAvatar: found.hasAvatar,
        isVisitingMember: true,
      },
    ]
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.status === 404) {
      return []
    }
    throw error
  }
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

  searchMembers: (keyword) => searchReceptionMembers(keyword),

  bookForMember: async (sessionId, memberId) =>
    (await http.post<ClassBookingDto>(`/class-sessions/${sessionId}/bookings`, { memberId })).data,

  bookingDetail: async (bookingId) =>
    (await http.get<ClassBookingDto>(`/class-bookings/${bookingId}`)).data,

  cancelBooking: async (bookingId) =>
    (await http.put<ClassBookingDto>(`/class-bookings/${bookingId}/cancel`)).data,
}
