import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as classTime from '../../classes/class-time'
import { hrApi } from '../api/hr-api'
import type { Shift, ShiftAttendance } from '../types/hr'
import { MyShiftsPage } from './MyShiftsPage'

// 08:00 thứ Bảy 05/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-05T01:00:00Z')

function shift(id: number, date: string, attendance: Partial<ShiftAttendance>): Shift {
  return {
    id,
    staffId: 4,
    staffCode: 'NV004',
    staffName: 'Trần Thị Bình',
    role: 'RECEPTIONIST',
    date,
    startTime: '06:00',
    endTime: '14:00',
    startAt: `${date}T06:00:00+07:00`,
    endAt: `${date}T14:00:00+07:00`,
    attendance: { status: 'ON_TIME', checkInAt: null, checkOutAt: null, ...attendance },
    started: attendance.status !== 'NOT_STARTED',
  }
}

const week = [
  shift(1, '2026-12-01', {}),
  shift(2, '2026-12-02', { status: 'LATE', checkInAt: '2026-12-01T23:25:00Z' }),
  shift(3, '2026-12-03', { status: 'ABSENT' }),
  shift(6, '2026-12-06', { status: 'NOT_STARTED' }),
]

const day = (name: RegExp) => screen.findByRole('region', { name })

beforeEach(() => {
  vi.spyOn(classTime, 'classNow').mockReturnValue(NOW)
  vi.spyOn(hrApi, 'myShifts').mockResolvedValue({
    from: '2026-11-30',
    to: '2026-12-06',
    shifts: week,
  })
})

describe('Ca của tôi (F13, M-13c)', () => {
  it('TC-F13.3.1-02c: mở tuần hiện tại và hiện đúng trạng thái chấm công', async () => {
    render(<MyShiftsPage />)

    expect(await within(await day(/Thứ Ba/)).findByText('Đúng giờ')).toBeVisible()
    expect(within(await day(/Thứ Tư/)).getByText('Đi muộn – vào 06:25')).toBeVisible()
    expect(within(await day(/Thứ Năm/)).getByText('Vắng')).toBeVisible()
    expect(within(await day(/Chủ nhật/)).getByText('Chưa diễn ra')).toBeVisible()
    expect(within(await day(/Thứ Hai/)).getByText('Không có ca')).toBeVisible()
    expect(hrApi.myShifts).toHaveBeenCalledWith({ from: '2026-11-30', to: '2026-12-06' })
  })

  it('TC-F13.3.1-01b: chỉ xem, không có nút vào ca, ra ca hay sửa', async () => {
    render(<MyShiftsPage />)
    await day(/Thứ Ba/)

    expect(screen.getAllByRole('button').map((button) => button.textContent)).toEqual([
      'Tuần trước',
      'Tuần này',
      'Tuần sau',
    ])
  })

  it('chuyển tuần thì gọi API đúng thứ Hai đến Chủ nhật', async () => {
    render(<MyShiftsPage />)
    const user = userEvent.setup()
    await day(/Thứ Ba/)
    await user.click(screen.getByRole('button', { name: 'Tuần sau' }))

    expect(hrApi.myShifts).toHaveBeenLastCalledWith({ from: '2026-12-07', to: '2026-12-13' })
  })
})
