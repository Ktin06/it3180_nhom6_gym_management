import {
  CrownOutlined,
  FireOutlined,
  HeartOutlined,
  RocketOutlined,
  SmileOutlined,
  StarOutlined,
  ThunderboltOutlined,
  TrophyOutlined,
} from '@ant-design/icons'
import type { RuleType } from './types/gamification'

/** Các khóa biểu tượng backend chấp nhận (contracts §4) và tên đọc được của chúng. */
export const BADGE_ICONS = {
  rocket: { icon: RocketOutlined, label: 'Tên lửa' },
  star: { icon: StarOutlined, label: 'Ngôi sao' },
  trophy: { icon: TrophyOutlined, label: 'Cúp' },
  crown: { icon: CrownOutlined, label: 'Vương miện' },
  fire: { icon: FireOutlined, label: 'Ngọn lửa' },
  thunderbolt: { icon: ThunderboltOutlined, label: 'Tia chớp' },
  heart: { icon: HeartOutlined, label: 'Trái tim' },
  smile: { icon: SmileOutlined, label: 'Mặt cười' },
}

export const isIconKey = (key: string | null): key is keyof typeof BADGE_ICONS =>
  key !== null && Object.hasOwn(BADGE_ICONS, key)

export const RULE_TYPE_LABELS: Record<RuleType, string> = {
  STREAK: 'Chuỗi ngày tập',
  CHECKIN_COUNT: 'Tổng số ngày tập',
}

export const ruleText = (ruleType: RuleType, threshold: number) =>
  `${RULE_TYPE_LABELS[ruleType]}: ${threshold} ngày`
