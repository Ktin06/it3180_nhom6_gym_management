import { Select } from 'antd'
import { useState, type ReactNode } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../../classes/ClassCalendar'
import { dashboardApi } from '../../dashboard/api/dashboard'

const loadBranches = () => dashboardApi.branches()

/** Chủ chuỗi không thuộc chi nhánh nào: chọn chi nhánh (mặc định chi nhánh đầu) rồi mới xem được. */
export function OwnerBranch({ children }: { children: (branchId: number) => ReactNode }) {
  const branches = useRemoteQuery(loadBranches, undefined)
  const [selected, setSelected] = useState<number>()
  const branchId = selected ?? branches.data?.[0]?.id
  return (
    <div className="class-calendar-page hr-page">
      <ClassQueryState
        {...branches}
        empty={branches.data?.length === 0}
        emptyLabel="Chưa có chi nhánh đang hoạt động."
      />
      {branches.data && branchId !== undefined && (
        <>
          <div className="class-calendar-field">
            <label htmlFor="hr-branch">Chi nhánh</label>
            <Select
              id="hr-branch"
              size="large"
              value={branchId}
              onChange={setSelected}
              options={branches.data.map(({ id, name }) => ({ value: id, label: name }))}
            />
          </div>
          {children(branchId)}
        </>
      )}
    </div>
  )
}
