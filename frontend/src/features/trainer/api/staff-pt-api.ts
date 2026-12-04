import { searchStaffMembers } from '../../../components/staff-member-search'
import { http } from '../../../services/http'
import type { MemberSummary } from '../../members/types/member'
import type {
  MemberPtSessionsQuery,
  PtSessionCompletionDto,
  PtSessionListItemDto,
} from '../types/trainer'

export interface StaffPtSessionsGateway {
  searchMembers(keyword: string): Promise<MemberSummary[]>
  listMemberPtSessions(
    memberId: number,
    query?: MemberPtSessionsQuery,
  ): Promise<PtSessionListItemDto[]>
  cancelPtSession(sessionId: number, reason?: string): Promise<PtSessionListItemDto>
  listOverduePtSessions(): Promise<PtSessionListItemDto[]>
  confirmPtSession(sessionId: number): Promise<PtSessionCompletionDto>
  noShowPtSession(sessionId: number): Promise<PtSessionCompletionDto>
}

export const staffPtApi: StaffPtSessionsGateway = {
  searchMembers: searchStaffMembers,

  listMemberPtSessions: async (memberId, query = {}) =>
    (await http.get<PtSessionListItemDto[]>(`/members/${memberId}/pt-sessions`, { params: query }))
      .data,

  cancelPtSession: async (sessionId, reason) =>
    (
      await http.post<PtSessionListItemDto>(
        `/pt-sessions/${sessionId}/cancel`,
        reason !== undefined ? { reason } : {},
      )
    ).data,

  listOverduePtSessions: async () =>
    (await http.get<PtSessionListItemDto[]>('/pt-sessions/overdue')).data,

  confirmPtSession: async (sessionId) =>
    (await http.patch<PtSessionCompletionDto>(`/pt-sessions/${sessionId}/confirm`)).data,

  noShowPtSession: async (sessionId) =>
    (await http.patch<PtSessionCompletionDto>(`/pt-sessions/${sessionId}/no-show`)).data,
}
