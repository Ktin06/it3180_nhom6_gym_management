import { Alert, Tabs, Typography } from 'antd'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../../classes/ClassCalendar'
import { gamificationApi } from '../api/gamification-api'
import { BadgeGrid } from '../components/BadgeGrid'
import { LeaderboardTable } from '../components/LeaderboardTable'
import { StreakCard } from '../components/StreakCard'
import '../gamification.css'

const loadAchievements = () => gamificationApi.achievements()
const loadLeaderboard = () => gamificationApi.leaderboard()

function AchievementsTab() {
  const query = useRemoteQuery(loadAchievements, undefined)
  const achievements = query.data
  return (
    <div className="gamification-page">
      <ClassQueryState {...query} empty={false} emptyLabel="" />
      {achievements && (
        <>
          <StreakCard achievements={achievements} />
          {achievements.totalDays === 0 && (
            <Alert type="info" title="Check-in lần đầu để nhận huy hiệu đầu tiên" />
          )}
          <BadgeGrid earned={achievements.earned} inProgress={achievements.inProgress} />
        </>
      )}
    </div>
  )
}

function LeaderboardTab() {
  const query = useRemoteQuery(loadLeaderboard, undefined)
  return (
    <div className="gamification-page">
      <ClassQueryState {...query} empty={false} emptyLabel="" />
      {query.data && <LeaderboardTable board={query.data} />}
    </div>
  )
}

/** M-19: chuỗi ngày tập, huy hiệu và bảng xếp hạng chi nhánh của chính hội viên. */
export function AchievementsPage() {
  return (
    <section className="gamification-page" aria-labelledby="achievements-heading">
      <Typography.Title level={2} id="achievements-heading">
        Thành tích
      </Typography.Title>
      <Tabs
        items={[
          { key: 'achievements', label: 'Thành tích', children: <AchievementsTab /> },
          { key: 'leaderboard', label: 'Bảng xếp hạng', children: <LeaderboardTab /> },
        ]}
      />
    </section>
  )
}
