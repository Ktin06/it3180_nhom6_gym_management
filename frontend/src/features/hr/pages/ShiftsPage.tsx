import { Select, Tabs, Typography } from 'antd'
import { useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../../classes/ClassCalendar'
import '../../classes/class-calendar.css'
import '../hr.css'
import { dashboardApi } from '../../dashboard/api/dashboard'
import { ShiftTab } from '../components/ShiftTab'
import { StaffTab } from '../components/StaffTab'

const loadBranches = () => dashboardApi.branches()

function HrTabs({ branchId, canManageShifts }: { branchId?: number; canManageShifts: boolean }) {
  return (
    <Tabs
      items={[
        {
          key: 'shifts',
          label: 'Ca làm',
          // Đổi chi nhánh thì tuần, bộ lọc và form bắt đầu lại.
          children: <ShiftTab key={branchId} branchId={branchId} canManage={canManageShifts} />,
        },
        {
          key: 'staff',
          label: 'Nhân viên',
          children: <StaffTab key={branchId} branchId={branchId} />,
        },
      ]}
    />
  )
}

/** Chủ chuỗi chọn chi nhánh; lịch ca chỉ xem, lương sửa được ở tab Nhân viên. */
function OwnerView() {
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
          <HrTabs branchId={branchId} canManageShifts={false} />
        </>
      )}
    </div>
  )
}

export function ShiftsPage() {
  const owner = useAuth().user?.role === 'SUPER_ADMIN'
  return (
    <section className="class-calendar-page hr-page" aria-labelledby="hr-shifts-heading">
      <header>
        <Typography.Title level={2} id="hr-shifts-heading">
          Ca làm và nhân viên
        </Typography.Title>
        <Typography.Text type="secondary">Giờ Việt Nam</Typography.Text>
      </header>
      {owner ? <OwnerView /> : <HrTabs canManageShifts />}
    </section>
  )
}
