import { App } from 'antd'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { BranchContext } from '../../../hooks/useSelectedBranch'
import type { BranchOption, CalendarSession } from '../class-api'
import type {
  ClassBookingDto,
  ReceptionBookingGateway,
  ReceptionMemberSummary,
} from '../reception-booking-api'
import { ReceptionClassBookingPage } from './ReceptionClassBookingPage'

const BRANCHES: BranchOption[] = [
  { id: 1, name: 'Chi nhánh Cầu Giấy' },
  { id: 2, name: 'Chi nhánh kiểm thử 2' },
]

const MEMBER: ReceptionMemberSummary = {
  id: 47,
  memberCode: 'HV000047',
  fullName: 'Nguyễn Minh Anh',
  phone: '0912345678',
  email: 'minhanh@example.com',
  status: 'ACTIVE',
  homeBranchId: 1,
  hasAvatar: false,
}

const VISITING_MEMBER: ReceptionMemberSummary = {
  id: 207,
  memberCode: 'HV997371',
  fullName: 'Hội viên QA 374 toàn chuỗi',
  phone: '0999737100',
  email: null,
  status: 'ACTIVE',
  homeBranchId: null,
  hasAvatar: false,
  isVisitingMember: true,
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

function renderPage(
  role: Role = 'RECEPTIONIST',
  api: ReceptionBookingGateway = makeGateway(),
  staffBranchId: number | null = null,
) {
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
          <BranchContext.Provider
            value={{
              branchId: staffBranchId,
              branches: [],
              owner: false,
              isChain: false,
              loading: false,
              needsSingleBranch: () => false,
              selectBranch: () => {},
              reload: () => {},
            }}
          >
            <ReceptionClassBookingPage api={api} />
          </BranchContext.Provider>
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
    expect(api.upcomingSessions).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 1 }))
    await user.click(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' }))

    expect(api.bookForMember).toHaveBeenCalledWith(11, 47)
    expect(await screen.findByText(/Đã đặt hộ lớp Yoga Buổi Sáng.*#91/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Hủy hộ Yoga Buổi Sáng' })).toBeInTheDocument()
  })

  async function expectBookingError(status: number, detail: string) {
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
  }

  it('TC-F8.1.1-02c: hiển thị lỗi khi đặt hộ hội viên không có gói hợp lệ', async () => {
    await expectBookingError(
      422,
      'Hội viên cần gói TIME đang ACTIVE, dùng được tại chi nhánh và còn hiệu lực ngày học.',
    )
  })

  it('TC-F8.1.1-03e: hiển thị lỗi khi đặt hộ vào lớp đã đủ chỗ', async () => {
    await expectBookingError(409, 'Lớp đã đủ chỗ')
  })

  it('TC-F8.1.1-05c: hiển thị lỗi khi đặt hộ trùng giờ', async () => {
    await expectBookingError(409, 'Hội viên đã có lịch trùng giờ. Hãy hủy buổi kia trước.')
  })

  it('TC-F8.1.1-02d: hiển thị lỗi khi đặt hộ hội viên đang bị khóa đặt lớp', async () => {
    await expectBookingError(422, 'Hội viên đang bị khóa đặt lớp.')
  })

  it('TC-F8.3.1-01c, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước rồi mới hủy theo mã với Popconfirm, cập nhật lại thẻ buổi lớp', async () => {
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
    expect(
      within(lookupSection).queryByRole('button', { name: 'Hủy theo mã' }),
    ).not.toBeInTheDocument()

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

  it('TC-F8.1.1-09c: quản lý chi nhánh thấy nút Đặt hộ bị khóa cùng lưu ý quyền', async () => {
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

  it('TC-F18.7.2-06c: lễ tân CN02 chọn hội viên gói toàn chuỗi từ chi nhánh khác, lọc lịch theo chi nhánh thao tác và đặt hộ được buổi CN02', async () => {
    const user = userEvent.setup()
    const cn02Session: CalendarSession = {
      ...UPCOMING_SESSION,
      id: 22,
      branchId: 2,
      branchName: 'Chi nhánh kiểm thử 2',
      className: 'Yoga Cơ bản CN02',
      roomName: 'Studio QA 374',
    }
    const cn02Booking: ClassBookingDto = {
      ...CREATED_BOOKING,
      id: 105,
      classSessionId: 22,
      memberId: 207,
    }
    const api = makeGateway({
      upcomingSessions: vi.fn().mockResolvedValue([UPCOMING_SESSION, cn02Session]),
      searchMembers: vi.fn().mockResolvedValue([VISITING_MEMBER]),
      bookForMember: vi.fn().mockResolvedValue(cn02Booking),
    })

    renderPage('RECEPTIONIST', api, 2)

    expect(await screen.findByText('Yoga Cơ bản CN02')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV997371')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))

    expect(await screen.findByText('Gói toàn chuỗi')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Chọn Hội viên QA 374 toàn chuỗi' }))

    expect(api.upcomingSessions).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 2 }))
    expect(screen.getByText(/· Gói toàn chuỗi/)).toBeInTheDocument()
    expect(screen.getByText('Khác chi nhánh đang thao tác')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Đặt hộ Yoga Buổi Sáng' })).toBeDisabled()

    const cn02BookButton = screen.getByRole('button', { name: 'Đặt hộ Yoga Cơ bản CN02' })
    expect(cn02BookButton).toBeEnabled()
    await user.click(cn02BookButton)

    expect(api.bookForMember).toHaveBeenCalledWith(22, 207)
    expect(await screen.findByText(/Đã đặt hộ lớp Yoga Cơ bản CN02.*#105/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Hủy hộ Yoga Cơ bản CN02' })).toBeInTheDocument()
  })
})
