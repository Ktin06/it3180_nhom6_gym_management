import { Card, Tag, Typography } from 'antd'
import type { ReactNode } from 'react'
import {
  addIsoDays,
  DAY_OF_WEEK_LABELS,
  formatVnDate,
  isoDayOfWeek,
} from '../../trainer/trainer-time'
import '../../classes/class-calendar.css'
import '../hr.css'
import { attendanceLabel, STAFF_ROLE_LABELS } from '../hr-format'
import type { Shift, ShiftAttendance } from '../types/hr'

const TAG_COLORS: Record<ShiftAttendance['status'], string | undefined> = {
  NOT_STARTED: undefined,
  ON_TIME: 'green',
  LATE: 'orange',
  EARLY_LEAVE: 'orange',
  ABSENT: 'red',
}

/** Bảy ngày của tuần, mỗi ngày các ca của ngày đó; không có `actions` thì chỉ xem. */
export function ShiftWeekTable({
  weekStart,
  shifts,
  showStaff = false,
  actions,
}: {
  weekStart: string
  shifts: Shift[]
  showStaff?: boolean
  actions?: (shift: Shift) => ReactNode
}) {
  return (
    <div>
      {Array.from({ length: 7 }, (_, offset) => {
        const date = addIsoDays(weekStart, offset)
        const heading = `${DAY_OF_WEEK_LABELS[isoDayOfWeek(date)]} · ${formatVnDate(date)}`
        const ofDay = shifts.filter((shift) => shift.date === date)
        return (
          <section key={date} className="hr-week-day" aria-label={heading}>
            <Typography.Title level={5}>{heading}</Typography.Title>
            {ofDay.length === 0 ? (
              <Typography.Text type="secondary">Không có ca</Typography.Text>
            ) : (
              <div className="class-calendar-grid">
                {ofDay.map((shift) => (
                  <Card key={shift.id} size="small">
                    <div>
                      <Typography.Text
                        strong
                      >{`${shift.startTime}–${shift.endTime}`}</Typography.Text>
                    </div>
                    {showStaff && (
                      <>
                        <div>{shift.staffName}</div>
                        <div>
                          <Typography.Text type="secondary">
                            {STAFF_ROLE_LABELS[shift.role]}
                          </Typography.Text>
                        </div>
                      </>
                    )}
                    <Tag color={TAG_COLORS[shift.attendance.status]}>
                      {attendanceLabel(shift.attendance)}
                    </Tag>
                    {actions && <div className="class-calendar-actions">{actions(shift)}</div>}
                  </Card>
                ))}
              </div>
            )}
          </section>
        )
      })}
    </div>
  )
}
