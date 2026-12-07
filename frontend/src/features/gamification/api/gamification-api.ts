import { http } from '../../../services/http'
import type {
  Achievements,
  Badge,
  BadgeInput,
  BadgeStatus,
  BadgeUpdateInput,
  Leaderboard,
} from '../types/gamification'

export const gamificationApi = {
  achievements: async () => (await http.get<Achievements>('/me/achievements')).data,

  leaderboard: async () => (await http.get<Leaderboard>('/me/leaderboard')).data,

  badges: async (status: BadgeStatus | undefined) =>
    (await http.get<Badge[]>('/badges', { params: { status } })).data,

  createBadge: async (input: BadgeInput) => (await http.post<Badge>('/badges', input)).data,

  updateBadge: async (id: number, input: BadgeUpdateInput) =>
    (await http.put<Badge>(`/badges/${id}`, input)).data,

  setBadgeStatus: async (id: number, action: 'activate' | 'deactivate') =>
    (await http.post<Badge>(`/badges/${id}/${action}`)).data,
}
