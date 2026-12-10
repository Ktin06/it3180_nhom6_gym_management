import { createContext, useContext } from 'react'
import type { Branch } from '../features/branches/types/branch'

export interface BranchSelection {
  branchId: number | null
  branch?: Branch
  branches: Branch[]
  owner: boolean
  isChain: boolean
  loading: boolean
  error?: unknown
  needsSingleBranch: () => boolean
  selectBranch: (id: number | null) => void
  reload: () => void
}

export const BranchContext = createContext<BranchSelection>({
  branchId: null,
  branches: [],
  owner: false,
  isChain: false,
  loading: false,
  needsSingleBranch: () => false,
  selectBranch: () => {},
  reload: () => {},
})

export function useSelectedBranch() {
  return useContext(BranchContext)
}
