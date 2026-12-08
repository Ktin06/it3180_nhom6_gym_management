import { Card, Empty, Progress, Tag, Typography } from 'antd'
import type { ReactNode } from 'react'
import { formatVnDateFromUtc } from '../../trainer/trainer-time'
import { ruleText } from '../badge-meta'
import type { BadgeInfo, BadgeProgress, EarnedBadge } from '../types/gamification'
import { BadgeIcon } from './BadgeIcon'

function BadgeCard({
  badge,
  extra,
  children,
}: {
  badge: BadgeInfo
  extra?: ReactNode
  children: ReactNode
}) {
  return (
    <Card size="small" role="article" aria-label={badge.name}>
      <div className="gamification-badge-heading">
        <BadgeIcon icon={badge.icon} />
        <Typography.Text strong>{badge.name}</Typography.Text>
        {extra}
      </div>
      <div>
        <Typography.Text type="secondary">
          {badge.description ?? ruleText(badge.ruleType, badge.threshold)}
        </Typography.Text>
      </div>
      {children}
    </Card>
  )
}

export function BadgeGrid({
  earned,
  inProgress,
}: {
  earned: EarnedBadge[]
  inProgress: BadgeProgress[]
}) {
  return (
    <>
      <Typography.Title level={4}>Đã đạt</Typography.Title>
      {earned.length === 0 ? (
        <Empty description="Chưa có huy hiệu nào." />
      ) : (
        <div className="gamification-grid">
          {earned.map((badge) => (
            <BadgeCard
              key={badge.code}
              badge={badge}
              extra={badge.isNew && <Tag color="gold">Mới</Tag>}
            >
              <div>Đạt ngày {formatVnDateFromUtc(badge.earnedAt)}</div>
            </BadgeCard>
          ))}
        </div>
      )}
      {inProgress.length > 0 && (
        <>
          <Typography.Title level={4}>Chưa đạt</Typography.Title>
          <div className="gamification-grid">
            {inProgress.map((badge) => (
              <BadgeCard key={badge.code} badge={badge}>
                <Progress
                  percent={Math.round((badge.progress / badge.threshold) * 100)}
                  showInfo={false}
                  aria-label={`Tiến độ ${badge.name}`}
                />
                <div>{`${badge.progress}/${badge.threshold}`}</div>
              </BadgeCard>
            ))}
          </div>
        </>
      )}
    </>
  )
}
