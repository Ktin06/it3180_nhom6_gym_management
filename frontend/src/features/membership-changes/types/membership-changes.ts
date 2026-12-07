export type FreezeStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'
export type TransferStatus = 'PENDING' | 'COMPLETED' | 'CANCELLED'
export interface FreezeInput {
  membershipId: number
  fromDate: string
  toDate: string
  reason: string
}
export interface TransferInput {
  fromMembershipId: number
  toMemberId: number
}
export interface FreezeRequest extends FreezeInput {
  id: number
  memberId: number
  memberName: string
  packageName: string
  days: number
  status: FreezeStatus
  requestedByName: string
  createdAt: string
}
export interface TransferRequest extends TransferInput {
  id: number
  fromMemberName: string
  toMemberName: string
  packageName: string
  status: TransferStatus
  fee: number
  invoiceId: number | null
  invoiceCode: string | null
  endDate: string
  remainingSessions: number | null
}
export interface ChangeQuery {
  page: number
  size: number
  status?: string
  memberId?: number
  branchId?: number
}
