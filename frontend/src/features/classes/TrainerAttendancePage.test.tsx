import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { classApi, type AttendanceRoster, type AttendanceRow } from './class-api'
import * as classTime from './class-time'
import { TrainerAttendancePage } from './TrainerAttendancePage'

const session: AttendanceRoster['session'] = {
  id: 17,
  startAt: '2026-12-02T18:00:00+07:00',
  endAt: '2026-12-02T19:00:00+07:00',
  status: 'COMPLETED',
}
const attended: AttendanceRow = {
  bookingId: 91,
  memberId: 47,
  memberCode: 'HV000047',
  fullName: 'Lê Hoa',
  status: 'ATTENDED',
  arrivedAt: null,
  attendanceMarkedBy: 7,
  updatedAt: session.startAt,
}
const booked: AttendanceRow = {
  ...attended,
  bookingId: 92,
  memberId: 48,
  memberCode: 'HV000048',
  fullName: 'Nguyễn An',
  status: 'BOOKED',
  attendanceMarkedBy: null,
}

function renderManagerAttendance(now: string, roster: AttendanceRoster) {
  vi.spyOn(classTime, 'useClassClock').mockReturnValue(new Date(now))
  vi.spyOn(classApi, 'roster').mockResolvedValue(roster)
  render(
    <MemoryRouter initialEntries={['/classes/17/diem-danh']}>
      <Routes>
        <Route path="/classes/:sessionId/diem-danh" element={<TrainerAttendancePage />} />
      </Routes>
    </MemoryRouter>,
  )
}

afterEach(() => vi.restoreAllMocks())

describe('quản lý sửa điểm danh M-04b', () => {
  it('từ 00:00 giờ Việt Nam, sửa được dòng đã điểm danh và khóa dòng chưa điểm danh hoặc đã hủy', async () => {
    const cancelled: AttendanceRow = {
      ...booked,
      bookingId: 93,
      memberId: 49,
      fullName: 'Trần Bình',
      status: 'CANCELLED',
    }
    renderManagerAttendance('2026-12-02T17:00:00Z', {
      session,
      bookings: [attended, booked, cancelled],
    })
    const mark = vi.spyOn(classApi, 'mark').mockResolvedValue({ ...attended, status: 'NO_SHOW' })
    const actions = await screen.findByRole('group', { name: 'Điểm danh Lê Hoa' })
    const absent = within(actions).getByRole('button', { name: 'Vắng' })
    expect(absent).toBeEnabled()
    expect(within(actions).getByRole('button', { name: 'Có mặt' })).toBeDisabled()
    for (const name of [booked.fullName, cancelled.fullName]) {
      const row = screen.getByRole('group', { name: `Điểm danh ${name}` })
      for (const button of within(row).getAllByRole('button')) expect(button).toBeDisabled()
    }
    expect(screen.getByRole('link', { name: 'Về lớp học' })).toHaveAttribute('href', '/classes')
    fireEvent.click(absent)
    expect(mark).toHaveBeenCalledWith(17, attended, 'NO_SHOW')
    expect(await screen.findByText('Đã lưu điểm danh của Lê Hoa.')).toBeInTheDocument()
  })

  it('trong ngày diễn ra, khóa mọi nút và hiện hướng dẫn cho quản lý', async () => {
    renderManagerAttendance('2026-12-02T16:59:59Z', { session, bookings: [attended, booked] })

    expect(
      await screen.findByText(/Quản lý chỉ sửa được điểm danh sau khi hết ngày/),
    ).toBeInTheDocument()
    for (const button of screen.getAllByRole('button')) expect(button).toBeDisabled()
  })
})
