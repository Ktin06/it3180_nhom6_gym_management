import { beforeEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { gamificationApi } from './gamification-api'

beforeEach(() => {
  vi.restoreAllMocks()
  for (const method of ['get', 'post', 'put'] as const) {
    vi.spyOn(http, method).mockResolvedValue({ data: {} })
  }
})

describe('API gamification (F19)', () => {
  it('API của hội viên không gửi mã hội viên hay chi nhánh', async () => {
    await gamificationApi.achievements()
    expect(http.get).toHaveBeenLastCalledWith('/me/achievements')
    await gamificationApi.leaderboard()
    expect(http.get).toHaveBeenLastCalledWith('/me/leaderboard')
  })

  it('gửi đúng đường dẫn khi quản lý danh mục huy hiệu', async () => {
    const input = {
      name: 'Chuỗi 14 ngày tập',
      description: null,
      icon: 'fire',
      ruleType: 'STREAK' as const,
      threshold: 14,
    }
    await gamificationApi.badges('ACTIVE')
    expect(http.get).toHaveBeenLastCalledWith('/badges', { params: { status: 'ACTIVE' } })
    await gamificationApi.createBadge({ code: 'BADGE_STREAK_14', ...input })
    expect(http.post).toHaveBeenLastCalledWith('/badges', { code: 'BADGE_STREAK_14', ...input })
    await gamificationApi.updateBadge(5, input)
    expect(http.put).toHaveBeenLastCalledWith('/badges/5', input)
    await gamificationApi.setBadgeStatus(5, 'deactivate')
    expect(http.post).toHaveBeenLastCalledWith('/badges/5/deactivate')
    await gamificationApi.setBadgeStatus(5, 'activate')
    expect(http.post).toHaveBeenLastCalledWith('/badges/5/activate')
  })
})
