import { App } from 'antd'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import type { MemberSummary } from '../../members/types/member'
import type { BranchOption, CalendarSession } from '../class-api'
import type { ClassBookingDto, ReceptionBookingGateway } from '../reception-booking-api'
import { ReceptionClassBookingPage } from './ReceptionClassBookingPage'

const BRANCHES: BranchOption[] = [{ id: 1, name: 'Chi nhánh Cầu Giấy' }]

const MEMBER: MemberSummary = {
  id: 47,
  memberCode: 'HV000047',
  fullName: 'Nguyễn Minh Anh',
  phone: '0912345678',
  email: 'minhanh@example.com',
  status: 'ACTIVE',
  homeBranchId: 1,
  hasAvatar: false,
}

const UPCOMING_SESSION: CalendarSession = {
  id: 11,
  branchId: 1,
  branchName: 'Chi nhánh Cầu Giấy',
  className: 'Yoga Buổi Sáng',
  roomName: 'Studio A',
  trainerName: 'Mai Anh',
  startAt: '2099-12-10T01:00:00Z',
  endAt: '2099-12-10T02:00:00Z',
  status: 'SCHEDULED',
}

const CREATED_BOOKING: ClassBookingDto = {
  id: 91,
  classSessionId: 11,
  memberId: 47,
  createdBy: 5,
  status: 'BOOKED',
  bookedAt: '2099-12-03T08:00:00Z',
  cancelledAt: null,
  cancelReason: null,
  isLateCancel: null,
  bookingLockedUntil: null,
}

function problemError(status: number, detail: string) {
  const err = new AxiosError('Request failed')
  err.response = {
    status,
    data: { detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return err
}

function makeGateway(overrides?: Partial<ReceptionBookingGateway>): ReceptionBookingGateway {
  return {
    branches: vi.fn().mockResolvedValue(BRANCHES),
    upcomingSessions: vi.fn().mockResolvedValue([UPCOMING_SESSION]),
    searchMembers: vi.fn().mockResolvedValue([MEMBER]),
    bookForMember: vi.fn().mockResolvedValue(CREATED_BOOKING),
    bookingDetail: vi.fn().mockResolvedValue(CREATED_BOOKING),
    cancelBooking: vi.fn().mockResolvedValue({
      ...CREATED_BOOKING,
      status: 'CANCELLED',
      cancelledAt: '2099-12-03T09:00:00Z',
      isLateCancel: false,
    }),
    ...overrides,
  }
}

function renderPage(role: Role = 'RECEPTIONIST', api: ReceptionBookingGateway = makeGateway()) {
  return {
    api,
    ...render(
      <App>
        <AuthContext.Provider
          value={{
            status: 'authenticated',
            user: { email: `${role.toLowerCase()}@gym.local`, role },
            sessionError: null,
            login: vi.fn(),
            register: vi.fn(),
            logout: vi.fn(),
            retrySession: vi.fn(),
            completePasswordChange: vi.fn(),
          }}
        >
          <ReceptionClassBookingPage api={api} />
        </AuthContext.Provider>
      </App>,
    ),
  }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('đặt và hủy lớp hộ tại quầy M-05 (F8)', () => {
  it('TC-F8.1.1-01e: lễ tân tìm hội viên, chọn buổi sắp tới, đặt hộ thành công và hiện mã chỗ đặt', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    renderPage('RECEPTIONIST', api)

    expect(await screen.findByText('Yoga Buổi Sáng')).toBeInTheDocument()

    const searchInput = screen.getByLabelText('Tìm hội viên')
    await user.type(searchInput, 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))

    expect(await screen.findByText('Nguyễn Minh Anh')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Chọn Nguyễn Minh Anh' }))

    expect(await screen.findByText(/Đang thao tác cho:/)).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' }))

    expect(api.bookForMember).toHaveBeenCalledWith(11, 47)
    expect(await screen.findByText(/Đã đặt hộ lớp Yoga Buổi Sáng.*#91/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Hủy hộ Yoga Buổi Sáng' })).toBeInTheDocument()
  })

  it.each([
    [
      'TC-F8.1.1-02c',
      422,
      'Hội viên cần gói TIME đang ACTIVE, dùng được tại chi nhánh và còn hiệu lực ngày học.',
    ],
    ['TC-F8.1.1-03e', 409, 'Lớp đã đủ chỗ'],
    ['TC-F8.1.1-05b', 409, 'Hội viên đã có lịch trùng giờ. Hãy hủy buổi kia trước.'],
    ['TC-F8.1.1-09b', 422, 'Hội viên đang bị khóa đặt lớp.'],
  ])('%s: hiển thị nguyên văn lỗi tiếng Việt từ backend khi đặt hộ bị từ chối', async (_tc, status, detail) => {
    const user = userEvent.setup()
    const api = makeGateway({
      bookForMember: vi.fn().mockRejectedValue(problemError(status, detail)),
    })
    renderPage('RECEPTIONIST', api)

    await screen.findByText('Yoga Buổi Sáng')
    await user.type(screen.getByLabelText('Tìm hội viên'), '0912345678')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Nguyễn Minh Anh' }))
    await user.click(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' }))

    expect(await screen.findByText(detail)).toBeInTheDocument()
  })

  it('TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: hủy hộ từ danh sách hoặc mã chỗ đặt và cảnh báo khi hủy sát giờ', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      cancelBooking: vi
        .fn()
        .mockResolvedValueOnce({
          ...CREATED_BOOKING,
          status: 'CANCELLED',
          isLateCancel: true,
          bookingLockedUntil: '2099-12-10T10:00:00Z',
        })
        .mockRejectedValueOnce(problemError(422, 'Chỗ đặt đã kết thúc hoặc không thể hủy.')),
    })
    renderPage('RECEPTIONIST', api)

    await screen.findByText('Yoga Buổi Sáng')
    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Nguyễn Minh Anh' }))
    await user.click(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' }))

    await user.click(await screen.findByRole('button', { name: 'Hủy hộ Yoga Buổi Sáng' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))

    expect(api.cancelBooking).toHaveBeenCalledWith(91)
    expect(await screen.findByText(/hủy sát giờ/i)).toBeInTheDocument()

    const lookupSection = screen.getByRole('region', { name: 'Tra cứu và hủy theo mã chỗ đặt' })
    await user.type(within(lookupSection).getByLabelText('Mã chỗ đặt'), '105')
    await user.click(within(lookupSection).getByRole('button', { name: 'Hủy theo mã' }))

    await waitFor(() => expect(api.cancelBooking).toHaveBeenCalledWith(105))
    expect(await screen.findByText('Chỗ đặt đã kết thúc hoặc không thể hủy.')).toBeInTheDocument()
  })
})
