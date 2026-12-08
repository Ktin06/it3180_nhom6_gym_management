/** Kiểu dữ liệu theo specs/019-f19-gamification/contracts/api.md. */

export type RuleType = 'STREAK' | 'CHECKIN_COUNT'

export type BadgeStatus = 'ACTIVE' | 'INACTIVE'

export interface BadgeInfo {
  code: string
  name: string
  description: string | null
  /** Khóa biểu tượng, không phải đường dẫn ảnh. */
  icon: string | null
  ruleType: RuleType
  threshold: number
}

export interface EarnedBadge extends BadgeInfo {
  earnedAt: string
  isNew: boolean
}

export interface BadgeProgress extends BadgeInfo {
  progress: number
}

export interface Achievements {
  currentStreak: number
  longestStreak: number
  totalDays: number
  lastCheckinDate: string | null
  streakStatus: 'NONE' | 'SAFE' | 'AT_RISK'
  earned: EarnedBadge[]
  inProgress: BadgeProgress[]
}

export interface LeaderboardRow {
  rank: number
  displayName: string
  days: number
  me: boolean
}

export interface Leaderboard {
  branchName: string
  /** `YYYY-MM`. */
  month: string
  top: LeaderboardRow[]
  myRank: number | null
  myDays: number
}

export interface Badge extends BadgeInfo {
  id: number
  status: BadgeStatus
  earnedCount: number
  createdAt: string
  updatedAt: string
}

export type BadgeUpdateInput = Omit<BadgeInfo, 'code'>

export type BadgeInput = BadgeInfo
