import { Alert, Skeleton } from 'antd'
import type { ReactNode } from 'react'
import { useSelectedBranch } from '../hooks/useSelectedBranch'

export function RequireSingleBranch({ children }: { children: ReactNode }) {
  const { loading, needsSingleBranch } = useSelectedBranch()
  if (loading) return <Skeleton active />
  if (needsSingleBranch()) {
    return (
      <Alert type="info" showIcon title="Chọn một chi nhánh trên thanh trên để xem trang này." />
    )
  }
  return children
}
