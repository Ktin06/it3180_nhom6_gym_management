import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as classTime from '../../classes/class-time'
import { gamificationApi } from '../api/gamification-api'
import type { Achievements, Leaderboard } from '../types/gamification'
import { AchievementsPage } from './AchievementsPage'

// 08:00 thứ Năm 10/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-10T01:00:00Z')

const achievements: Achievements = {
  currentStreak: 3,
  longestStreak: 4,
  totalDays: 7,
  lastCheckinDate: '2026-12-09',
  streakStatus: 'SAFE',
  earned: [
    {
      code: 'BADGE_DAYS_010',
      name: '10 ngày tập',
      description: null,
      icon: 'star',
      ruleType: 'CHECKIN_COUNT',
      threshold: 10,
      earnedAt: '2026-12-04T03:00:00Z',
      isNew: true,
    },
    {
      code: 'BADGE_CHECKIN_FIRST',
      name: 'Lần đầu đi tập',
      description: 'Check-in lần đầu',
      icon: 'rocket',
      ruleType: 'CHECKIN_COUNT',
      threshold: 1,
      earnedAt: '2026-12-03T03:00:00Z',
      isNew: false,
    },
  ],
  inProgress: [
    {
      code: 'BADGE_STREAK_07',
      name: 'Chuỗi 7 ngày tập',
      description: null,
      icon: null,
      ruleType: 'STREAK',
      threshold: 7,
      progress: 4,
    },
  ],
}

const board: Leaderboard = {
  branchName: 'Chi nhánh Cầu Giấy',
  month: '2026-12',
  top: Array.from({ length: 10 }, (_, index) => ({
    rank: index + 1,
    displayName: `Người ${index + 1}`,
    days: 20 - index,
    me: false,
  })),
  myRank: 13,
  myDays: 5,
}

const badge = (name: string) => screen.findByRole('article', { name })
const stat = (name: string) => screen.getByRole('group', { name })

async function openLeaderboard() {
  await userEvent.setup().click(screen.getByRole('tab', { name: 'Bảng xếp hạng' }))
}

beforeEach(() => {
  vi.restoreAllMocks()
  vi.spyOn(classTime, 'classNow').mockReturnValue(NOW)
  vi.spyOn(gamificationApi, 'achievements').mockResolvedValue(achievements)
  vi.spyOn(gamificationApi, 'leaderboard').mockResolvedValue(board)
})

describe('Thành tích của hội viên (F19, M-19)', () => {
  it('TC-F19.2.1-01c: hiện chuỗi hiện tại, chuỗi dài nhất và tổng số ngày tập', async () => {
    render(<AchievementsPage />)
    await badge('10 ngày tập')

    expect(stat('Chuỗi hiện tại')).toHaveTextContent('3')
    expect(stat('Chuỗi dài nhất')).toHaveTextContent('4')
    expect(stat('Tổng số ngày tập')).toHaveTextContent('7')
    expect(screen.getByText('Hôm nay được nghỉ. Ngày mai tập để giữ chuỗi')).toBeVisible()
  })

  it.each([
    ['2026-12-10', 'SAFE', 'Hôm nay đã tập. Ngày mai được nghỉ'],
    ['2026-12-08', 'AT_RISK', 'Hôm nay tập để giữ chuỗi'],
    ['2026-12-01', 'NONE', 'Bắt đầu chuỗi mới hôm nay'],
  ] as const)(
    'TC-F19.2.1-02c: ngày tập gần nhất %s thì nhắc đúng câu',
    async (lastCheckinDate, streakStatus, reminder) => {
      vi.mocked(gamificationApi.achievements).mockResolvedValue({
        ...achievements,
        lastCheckinDate,
        streakStatus,
      })
      render(<AchievementsPage />)

      expect(await screen.findByText(reminder)).toBeVisible()
    },
  )

  it('TC-F19.2.1-07b: chỉ huy hiệu vừa đạt có nhãn "Mới"', async () => {
    render(<AchievementsPage />)

    expect(within(await badge('10 ngày tập')).getByText('Mới')).toBeVisible()
    expect(within(await badge('Lần đầu đi tập')).queryByText('Mới')).not.toBeInTheDocument()
    expect(within(await badge('Lần đầu đi tập')).getByText('Đạt ngày 03/12/2026')).toBeVisible()
  })

  it('TC-F19.2.1-03b: huy hiệu chưa đạt có tiến độ hiện có trên cần đạt', async () => {
    render(<AchievementsPage />)
    const card = await badge('Chuỗi 7 ngày tập')

    expect(within(card).getByText('4/7')).toBeVisible()
    expect(within(card).getByRole('progressbar')).toHaveAttribute('aria-valuenow', '57')
  })

  it('hội viên chưa tập ngày nào thấy lời mời check-in lần đầu', async () => {
    vi.mocked(gamificationApi.achievements).mockResolvedValue({
      ...achievements,
      currentStreak: 0,
      longestStreak: 0,
      totalDays: 0,
      lastCheckinDate: null,
      streakStatus: 'NONE',
      earned: [],
    })
    render(<AchievementsPage />)

    expect(await screen.findByText('Check-in lần đầu để nhận huy hiệu đầu tiên')).toBeVisible()
    expect(screen.getByText('Ngày tập gần nhất:')).toBeVisible()
    expect(screen.getByText('—')).toBeVisible()
  })

  it('TC-F19.2.1-01d: hiện dòng Ngày tập gần nhất khi có lastCheckinDate', async () => {
    vi.mocked(gamificationApi.achievements).mockResolvedValue({
      ...achievements,
      lastCheckinDate: '2026-12-06',
    })
    render(<AchievementsPage />)

    expect(await screen.findByText('Ngày tập gần nhất:')).toBeVisible()
    expect(screen.getByText('06/12/2026')).toBeVisible()
  })

  it('lỗi tải thì hiện câu của máy chủ và thử lại được', async () => {
    vi.mocked(gamificationApi.achievements).mockRejectedValueOnce(new Error('Mất kết nối.'))
    render(<AchievementsPage />)
    expect(await screen.findByText('Mất kết nối.')).toBeVisible()
    await userEvent.setup().click(screen.getByRole('button', { name: 'Thử lại' }))

    expect(await badge('10 ngày tập')).toBeVisible()
  })

  it('TC-F19.3.1-05b: đứng ngoài 10 dòng đầu vẫn thấy hạng của mình', async () => {
    render(<AchievementsPage />)
    await openLeaderboard()

    expect(await screen.findByText('Chi nhánh Cầu Giấy · Tháng 12/2026')).toBeVisible()
    // Một dòng tiêu đề và đúng 10 dòng dẫn đầu.
    expect(screen.getAllByRole('row')).toHaveLength(11)
    expect(screen.getByText('Hạng của bạn: 13 · 5 ngày tập')).toBeVisible()
  })

  it('TC-F19.3.1-01b: dòng của mình trong top có nhãn "Bạn", không lặp dòng riêng', async () => {
    vi.mocked(gamificationApi.leaderboard).mockResolvedValue({
      ...board,
      top: [
        { rank: 1, displayName: 'Tú N.A.', days: 15, me: false },
        { rank: 2, displayName: 'Hà T.T.', days: 12, me: true },
      ],
      myRank: 2,
      myDays: 12,
    })
    render(<AchievementsPage />)
    await openLeaderboard()

    const mine = await screen.findByRole('row', { name: /Hà T\.T\./ })
    expect(within(mine).getByText('Bạn')).toBeVisible()
    expect(screen.queryByText(/Hạng của bạn/)).not.toBeInTheDocument()
  })

  it('chưa ai tập trong tháng thì báo trống và chưa có hạng', async () => {
    vi.mocked(gamificationApi.leaderboard).mockResolvedValue({
      ...board,
      top: [],
      myRank: null,
      myDays: 0,
    })
    render(<AchievementsPage />)
    await openLeaderboard()

    expect(await screen.findByText('Chưa có ai tập trong tháng này')).toBeVisible()
    expect(screen.getByText('Chưa có hạng tháng này · 0 ngày tập')).toBeVisible()
  })
})
