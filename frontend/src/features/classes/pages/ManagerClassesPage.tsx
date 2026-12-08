import { Tabs, Typography } from 'antd'
import { useAuth } from '../../../auth/useAuth'
import '../class-calendar.css'
import { BookingUnlockTab } from '../components/BookingUnlockTab'
import { ScheduleTab } from '../components/ScheduleTab'
import { ManagerSessionTab, OwnerSessionTab } from '../components/SessionTab'

export function ManagerClassesPage() {
  const owner = useAuth().user?.role === 'SUPER_ADMIN'
  return (
    <section className="class-calendar-page" aria-labelledby="manager-class-heading">
      <header>
        <Typography.Title level={2} id="manager-class-heading">
          Quản lý lớp học
        </Typography.Title>
        <Typography.Text type="secondary">Giờ Việt Nam</Typography.Text>
      </header>
      {owner ? (
        <OwnerSessionTab />
      ) : (
        <Tabs
          items={[
            { key: 'sessions', label: 'Buổi học', children: <ManagerSessionTab /> },
            { key: 'schedules', label: 'Lịch lặp', children: <ScheduleTab /> },
            { key: 'unlock', label: 'Gỡ khóa đặt lớp', children: <BookingUnlockTab /> },
          ]}
        />
      )}
    </section>
  )
}
