import type { HeldMembership } from '../packages/types/sale'
import { formatVnDate } from '../trainer/trainer-time'

export function membershipLabel(membership: HeldMembership) {
  const endDate = formatVnDate(membership.endDate)
  const sessions = membership.remainingSessions
  return `${membership.packageName} · Hết hạn ${endDate}${sessions == null ? '' : ` · Còn ${sessions} buổi`}`
}
