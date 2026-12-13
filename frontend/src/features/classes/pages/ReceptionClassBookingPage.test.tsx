import { App } from 'antd'
import { render, screen, within } from '@testing-library/react'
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
    expect(api.upcomingSessions).toHaveBeenLastCalledWith(
      expect.objectContaining({ branchId: 1 }),
    )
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

  it('TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước rồi mới hủy theo mã với Popconfirm, cập nhật lại thẻ buổi lớp', async () => {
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

    expect(await screen.findByText('Đã đặt (#91)')).toBeInTheDocument()

    const lookupSection = screen.getByRole('region', { name: 'Tra cứu và hủy theo mã chỗ đặt' })
    expect(within(lookupSection).queryByRole('button', { name: 'Hủy theo mã' })).not.toBeInTheDocument()

    await user.type(within(lookupSection).getByLabelText('Mã chỗ đặt'), '91')
    await user.click(within(lookupSection).getByRole('button', { name: 'Tra cứu' }))
    expect(api.bookingDetail).toHaveBeenCalledWith(91)

    await user.click(await within(lookupSection).findByRole('button', { name: 'Hủy theo mã' }))
    expect(api.cancelBooking).not.toHaveBeenCalled()
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))

    expect(api.cancelBooking).toHaveBeenCalledWith(91)
    expect(await screen.findByText(/hủy sát giờ/i)).toBeInTheDocument()
    expect(await screen.findByText('Đã hủy (#91)')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' })).toBeInTheDocument()
  })

  it('TC-F8.1.1-09b: quản lý chi nhánh thấy nút Đặt hộ bị khóa cùng lưu ý quyền', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    renderPage('BRANCH_MANAGER', api)

    expect(await screen.findByText(/chỉ cho phép Lễ tân/)).toBeInTheDocument()
    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Nguyễn Minh Anh' }))

    expect(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' })).toBeDisabled()
  })

  it('TC-F8.1.1-01f: thẻ Buổi lớp sắp tới cho phép xuống dòng phần nhắc chọn hội viên để không cắt tiêu đề ở 360px', async () => {
    const user = userEvent.setup()
    const { container } = renderPage('RECEPTIONIST')

    expect(await screen.findByText('Yoga Buổi Sáng')).toBeInTheDocument()
    const card = container.querySelector('.reception-sessions-card')
    expect(card).not.toBeNull()
    const head = card?.querySelector('.ant-card-head') as HTMLElement
    expect(within(head).getByText('Buổi lớp sắp tới')).toBeInTheDocument()
    expect(within(head).getByText('Chọn hội viên trước khi bấm Đặt hộ')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Nguyễn Minh Anh' }))

    expect(within(head).getByText('Buổi lớp sắp tới')).toBeInTheDocument()
    expect(within(head).queryByText('Chọn hội viên trước khi bấm Đặt hộ')).not.toBeInTheDocument()
  })
})
