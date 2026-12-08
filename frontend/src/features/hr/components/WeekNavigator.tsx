import { Button, Typography } from 'antd'
import { addIsoDays, formatVnDate } from '../../trainer/trainer-time'
import '../hr.css'
import { currentWeekStart } from '../hr-format'

/** Chuyển tuần thứ Hai–Chủ nhật; `weekStart` là ngày thứ Hai (`YYYY-MM-DD`). */
export function WeekNavigator({
  weekStart,
  onChange,
}: {
  weekStart: string
  onChange: (weekStart: string) => void
}) {
  const thisWeek = currentWeekStart()
  return (
    <div className="hr-week-navigator">
      <Button onClick={() => onChange(addIsoDays(weekStart, -7))}>Tuần trước</Button>
      <Button disabled={weekStart === thisWeek} onClick={() => onChange(thisWeek)}>
        Tuần này
      </Button>
      <Button onClick={() => onChange(addIsoDays(weekStart, 7))}>Tuần sau</Button>
      <Typography.Text strong>
        {formatVnDate(weekStart)} – {formatVnDate(addIsoDays(weekStart, 6))}
      </Typography.Text>
    </div>
  )
}
