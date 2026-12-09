import { useEffect, useState, type ReactNode } from 'react'
import { getSessionEpoch, getSessionSubject, subscribeToSessionExpiry } from '../auth/session-store'
import { useAuth } from '../auth/useAuth'
import { branchesApi } from '../features/branches/api/branches-api'
import type { Branch } from '../features/branches/types/branch'
import { BranchContext } from '../hooks/useSelectedBranch'
import { useRemoteQuery } from '../services/use-remote-query'

function saveBranch(key: string | undefined, id: number | null) {
  if (!key) return
  try {
    if (id === null) localStorage.removeItem(key)
    else localStorage.setItem(key, String(id))
  } catch {
    // Giữ lựa chọn trong tab nếu trình duyệt chặn localStorage.
  }
}

function readBranch(key?: string) {
  if (!key) return null
  try {
    const id = Number(localStorage.getItem(key))
    return Number.isSafeInteger(id) && id > 0 ? id : null
  } catch {
    return null
  }
}

export function BranchProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  if (!user || user.role === 'MEMBER') return children
  const subject = getSessionSubject()
  const owner = user.role === 'SUPER_ADMIN'
  return (
    <StaffBranches
      key={`${getSessionEpoch()}:${subject}:${user.role}`}
      owner={owner}
      storageKey={owner && subject ? `gym.selectedBranch.${subject}` : undefined}
    >
      {children}
    </StaffBranches>
  )
}

function StaffBranches({
  children,
  owner,
  storageKey,
}: {
  children: ReactNode
  owner: boolean
  storageKey?: string
}) {
  const query = useRemoteQuery(branchesApi.list, undefined)
  const [selected, setSelected] = useState(() => readBranch(storageKey))
  const [known, setKnown] = useState<Branch[]>()
  if (query.data && query.data !== known) setKnown(query.data)
  const branches = query.data ?? known
  const branch = owner ? branches?.find((item) => item.id === selected) : branches?.[0]
  const missingSelection = owner && selected !== null && Boolean(query.data) && !branch
  if (missingSelection) setSelected(null)

  useEffect(() => subscribeToSessionExpiry(() => saveBranch(storageKey, null)), [storageKey])
  useEffect(() => saveBranch(storageKey, selected), [selected, storageKey])

  // Chờ xác định phạm vi cho đến khi tải được danh sách chi nhánh.
  const loading = branches === undefined
  const isChain = owner && !loading && !branch
  return (
    <BranchContext.Provider
      value={{
        branchId: branch?.id ?? null,
        branch,
        branches: branches ?? [],
        owner,
        isChain,
        loading,
        error: query.error,
        needsSingleBranch: () => isChain,
        selectBranch: (id) => {
          if (owner && (id === null || branches?.some((item) => item.id === id))) setSelected(id)
        },
        reload: query.reload,
      }}
    >
      {children}
    </BranchContext.Provider>
  )
}
