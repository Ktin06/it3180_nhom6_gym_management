import { Typography } from 'antd'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../../classes/ClassCalendar'
import '../../classes/class-calendar.css'
import { addIsoDays } from '../../trainer/trainer-time'
import { hrApi } from '../api/hr-api'
import { ShiftWeekTable } from '../components/ShiftWeekTable'
import { WeekNavigator } from '../components/WeekNavigator'
import { currentWeekStart } from '../hr-format'

const loadMine = (weekStart: string) =>
  hrApi.myShifts({ from: weekStart, to: addIsoDays(weekStart, 6) })

/** M-13c: ca và chấm công của chính người đăng nhập, chỉ xem. */
export function MyShiftsPage() {
  const week = useRemoteQuery(loadMine, currentWeekStart())
  return (
    <section className="class-calendar-page" aria-labelledby="my-shifts-heading">
      <header>
        <Typography.Title level={2} id="my-shifts-heading">
          Ca của tôi
        </Typography.Title>
        <Typography.Text type="secondary">Giờ Việt Nam</Typography.Text>
      </header>
      <WeekNavigator weekStart={week.query} onChange={week.changeQuery} />
      <ClassQueryState {...week} empty={false} emptyLabel="" />
      {week.data && <ShiftWeekTable weekStart={week.query} shifts={week.data.shifts} />}
    </section>
  )
}
