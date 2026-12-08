import { BADGE_ICONS, isIconKey } from '../badge-meta'

/** Biểu tượng theo khóa; khóa rỗng hoặc lạ dùng chiếc cúp. */
export function BadgeIcon({ icon }: { icon: string | null }) {
  const Icon = BADGE_ICONS[isIconKey(icon) ? icon : 'trophy'].icon
  return <Icon className="gamification-icon" aria-hidden />
}
