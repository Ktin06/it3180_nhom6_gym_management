import type { PageQuery, PageResponse, Status } from '../../../services/list-types'

export type Gender = 'MALE' | 'FEMALE' | 'OTHER'

/** DTO F2 đã merge vào main tại 872386d (#97); không gửi ảnh/email/chi nhánh trong form. */
export interface MemberSummary {
  id: number
  memberCode: string
  fullName: string
  phone: string
  email: string | null
  status: Status
  homeBranchId: number
  hasAvatar: boolean
}

export interface MemberDetail extends MemberSummary {
  userId: number | null
  gender: Gender | null
  dob: string | null
  createdAt: string
  updatedAt: string
}

export interface MemberInput {
  fullName: string
  phone: string
  gender: Gender | null
  dob: string | null
}

export interface MemberUpdate extends MemberInput {
  status: Status
}

export interface MemberQuery extends PageQuery {
  keyword?: string
  status?: Status
  branchId?: number
}

export interface CreateMemberAccountInput {
  email: string
}

export interface CreateMemberAccountResult {
  memberId: number
  userId: number
  email: string
}

export interface MembersGateway {
  list(query: MemberQuery): Promise<PageResponse<MemberSummary>>
  detail(id: number): Promise<MemberDetail>
  create(input: MemberInput): Promise<MemberDetail>
  update(id: number, input: MemberUpdate): Promise<MemberDetail>
  getAvatar(id: number): Promise<Blob>
  uploadAvatar(id: number, file: File): Promise<void>
  createAccount(id: number, input: CreateMemberAccountInput): Promise<CreateMemberAccountResult>
}
