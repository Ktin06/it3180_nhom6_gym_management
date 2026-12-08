import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Shift } from '../types/hr'
import { AttendanceModal } from './AttendanceModal'

// Ca 06:00–14:00 ngày 03/12/2026 giờ Việt Nam.
const shift: Shift = {
  id: 51,
  staffId: 4,
  staffCode: 'NV004',
  staffName: 'Trần Thị Bình',
  role: 'RECEPTIONIST',
  date: '2026-12-03',
  startTime: '06:00',
  endTime: '14:00',
  startAt: '2026-12-02T23:00:00Z',
  endAt: '2026-12-03T07:00:00Z',
  attendance: { status: 'ON_TIME', checkInAt: null, checkOutAt: null },
  started: true,
}

function renderModal(row: Shift = shift) {
  const onSubmit = vi.fn()
  render(
    <AttendanceModal
      shift={row}
      saving={false}
      blocked={false}
      onSubmit={onSubmit}
      onClose={() => {}}
    />,
  )
  return { onSubmit, user: userEvent.setup() }
}

describe('Chấm công một ca (F13)', () => {
  it('TC-F13.2.1-03b: ô giờ vào chỉ hiện khi đi muộn, giờ ra chỉ khi về sớm', async () => {
    const { onSubmit, user } = renderModal()
    expect(screen.queryByLabelText('Giờ vào thực tế')).not.toBeInTheDocument()
    expect(screen.queryByLabelText('Giờ ra thực tế')).not.toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: 'Về sớm' }))
    expect(screen.getByLabelText('Giờ ra thực tế')).toBeInTheDocument()
    expect(screen.queryByLabelText('Giờ vào thực tế')).not.toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: 'Đi muộn' }))
    expect(screen.queryByLabelText('Giờ ra thực tế')).not.toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Giờ vào thực tế'), { target: { value: '06:25' } })
    await user.click(screen.getByRole('button', { name: 'Lưu chấm công' }))

    expect(onSubmit).toHaveBeenCalledWith({
      status: 'LATE',
      checkInTime: '06:25',
      checkOutTime: null,
    })
  })

  it('TC-F13.2.1-04b: không gửi giờ vào trống hoặc ngoài ca', async () => {
    const { onSubmit, user } = renderModal()
    const message = 'Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca.'
    await user.click(screen.getByRole('radio', { name: 'Đi muộn' }))
    for (const value of ['', '06:00', '14:00']) {
      fireEvent.change(screen.getByLabelText('Giờ vào thực tế'), { target: { value } })
      await user.click(screen.getByRole('button', { name: 'Lưu chấm công' }))
      expect(screen.getByText(message)).toBeInTheDocument()
    }
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('TC-F13.2.1-06b: mở lại ca đã ghi thì giữ nguyên giờ đã lưu, kể cả phần giây', async () => {
    const { onSubmit, user } = renderModal({
      ...shift,
      attendance: { status: 'LATE', checkInAt: '2026-12-02T23:25:30Z', checkOutAt: null },
    })
    expect(screen.getByRole('radio', { name: 'Đi muộn' })).toBeChecked()
    expect(screen.getByLabelText('Giờ vào thực tế')).toHaveValue('06:25')
    await user.click(screen.getByRole('button', { name: 'Lưu chấm công' }))

    expect(onSubmit).toHaveBeenCalledWith({
      status: 'LATE',
      checkInTime: '06:25:30',
      checkOutTime: null,
    })
  })
})
