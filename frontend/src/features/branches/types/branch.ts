import type { Status } from '../../../services/list-types'

export interface BranchInput {
  name: string
  address: string | null
  phone: string | null
  openTime: string
  closeTime: string
  capacity: number | null
}

export interface CreateBranchInput extends BranchInput {
  code: string
}

export interface Branch extends CreateBranchInput {
  id: number
  status: Status
  isDefault: boolean
  createdAt: string
  updatedAt: string
}

export interface BranchOpenItems {
  branchId: number
  activeStaff: number
  openMemberships: number
  upcomingClassSessions: number
  upcomingPtSessions: number
  pendingInvoices: number
}
