import { Tabs, Typography } from 'antd'
import { useAuth } from '../../../auth/useAuth'
import '../../classes/class-calendar.css'
import '../hr.css'
import { OwnerBranch } from '../components/OwnerBranch'
import { ShiftTab } from '../components/ShiftTab'
import { StaffTab } from '../components/StaffTab'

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
      {owner ? (
        // Chủ chuỗi chỉ xem lịch ca, sửa được lương ở tab Nhân viên.
        <OwnerBranch>
          {(branchId) => <HrTabs branchId={branchId} canManageShifts={false} />}
        </OwnerBranch>
      ) : (
        <HrTabs canManageShifts />
      )}
    </section>
  )
}
