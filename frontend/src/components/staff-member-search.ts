import { membersApi } from '../features/members/api/members'
import type { MemberSummary } from '../features/members/types/member'

/** Tìm hội viên đang hoạt động trong chi nhánh nhân viên bằng API F2. */
export async function searchStaffMembers(keyword: string): Promise<MemberSummary[]> {
  const res = await membersApi.list({ keyword, page: 0, size: 20 })
  return res.content
}
