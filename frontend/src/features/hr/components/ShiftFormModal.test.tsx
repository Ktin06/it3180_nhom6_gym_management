import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as classTime from '../../classes/class-time'
import type { StaffMember } from '../types/hr'
import { ShiftFormModal } from './ShiftFormModal'

const staff: StaffMember[] = [
  {
    id: 4,
    staffCode: 'NV004',
    fullName: 'Trần Thị Bình',
    role: 'RECEPTIONIST',
    phone: null,
    baseSalary: 5_000_000,
    commissionPercent: null,
    canEditSalary: true,
  },
]

function renderModal() {
  const onSubmit = vi.fn()
  render(
    <ShiftFormModal
      staff={staff}
      saving={false}
      blocked={false}
      onSubmit={onSubmit}
      onClose={() => {}}
    />,
  )
  return { onSubmit, user: userEvent.setup() }
}

function fill(label: string, value: string) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
}

// 08:00 ngày 05/12/2026 giờ Việt Nam.
beforeEach(() => {
  vi.spyOn(classTime, 'classNow').mockReturnValue(new Date('2026-12-05T01:00:00Z'))
})

describe('Form xếp ca (F13)', () => {
  it('TC-F13.1.1-01b: gửi đúng nhân viên, ngày, giờ bắt đầu và giờ kết thúc', async () => {
    const { onSubmit, user } = renderModal()
    await user.click(screen.getByRole('combobox', { name: 'Nhân viên' }))
    await user.click(await screen.findByTitle('Trần Thị Bình · Lễ tân'))
    fill('Ngày', '2026-12-10')
    fill('Giờ bắt đầu', '06:00')
    fill('Giờ kết thúc', '14:00')
    await user.click(screen.getByRole('button', { name: 'Lưu ca' }))

    expect(onSubmit).toHaveBeenCalledWith({
      staffId: 4,
      date: '2026-12-10',
      startTime: '06:00',
      endTime: '14:00',
    })
  })

  it('TC-F13.1.1-04b, TC-F13.1.1-05b: không gửi ca ngược giờ hoặc ca đã bắt đầu', async () => {
    const { onSubmit, user } = renderModal()
    await user.click(screen.getByRole('combobox', { name: 'Nhân viên' }))
    await user.click(await screen.findByTitle('Trần Thị Bình · Lễ tân'))
    fill('Ngày', '2026-12-10')
    fill('Giờ bắt đầu', '14:00')
    fill('Giờ kết thúc', '14:00')
    await user.click(screen.getByRole('button', { name: 'Lưu ca' }))
    expect(
      screen.getByText('Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày.'),
    ).toBeInTheDocument()

    fill('Ngày', '2026-12-05')
    fill('Giờ bắt đầu', '07:00')
    fill('Giờ kết thúc', '12:00')
    await user.click(screen.getByRole('button', { name: 'Lưu ca' }))
    expect(screen.getByText('Chỉ xếp ca chưa bắt đầu.')).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })
})
