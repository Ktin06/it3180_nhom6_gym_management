import { Card, Statistic, Typography } from 'antd'
import { classNow } from '../../classes/class-time'
import { vnDateIso } from '../../trainer/trainer-time'
import type { Achievements } from '../types/gamification'

function reminder({ streakStatus, lastCheckinDate }: Achievements) {
  if (streakStatus === 'AT_RISK') return 'Hôm nay tập để giữ chuỗi'
  if (streakStatus === 'NONE') return 'Bắt đầu chuỗi mới hôm nay'
  return lastCheckinDate === vnDateIso(classNow())
    ? 'Hôm nay đã tập. Ngày mai được nghỉ'
    : 'Hôm nay được nghỉ. Ngày mai tập để giữ chuỗi'
}

export function StreakCard({ achievements }: { achievements: Achievements }) {
  const stats = [
    { title: 'Chuỗi hiện tại', value: achievements.currentStreak },
    { title: 'Chuỗi dài nhất', value: achievements.longestStreak },
    { title: 'Tổng số ngày tập', value: achievements.totalDays },
  ]
  return (
    <Card>
      <div className="gamification-stats">
        {stats.map(({ title, value }) => (
          <div key={title} role="group" aria-label={title}>
            <Statistic title={title} value={value} />
          </div>
        ))}
      </div>
      <Typography.Paragraph strong>{reminder(achievements)}</Typography.Paragraph>
    </Card>
  )
}
