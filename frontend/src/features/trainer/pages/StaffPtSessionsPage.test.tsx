import { App } from 'antd'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import type { MemberSummary } from '../../members/types/member'
import type { StaffPtSessionsGateway } from '../api/staff-pt-api'
import type { PtSessionCompletionDto, PtSessionListItemDto } from '../types/trainer'
import { StaffPtSessionsPage } from './StaffPtSessionsPage'

const MEMBER: MemberSummary = {
  id: 47,
  memberCode: 'HV000047',
  fullName: 'Lê Thị Hoa',
  phone: '0987654321',
  email: 'hoa@example.com',
  status: 'ACTIVE',
  homeBranchId: 1,
  hasAvatar: false,
}

const UPCOMING_PT: PtSessionListItemDto = {
  id: 301,
  trainerId: 8,
  trainerCode: 'PT0008',
  trainerName: 'Trần Văn Nam',
  memberId: 47,
  memberCode: 'HV000047',
  memberName: 'Lê Thị Hoa',
  membershipId: 201,
  branchId: 1,
  startAt: '2099-12-15T02:00:00Z',
  endAt: '2099-12-15T03:00:00Z',
  status: 'BOOKED',
  confirmedAt: null,
  cancelledAt: null,
  note: 'Buổi vai lưng',
}

const OVERDUE_PT: PtSessionListItemDto = {
  id: 299,
  trainerId: 8,
  trainerCode: 'PT0008',
  trainerName: 'Trần Văn Nam',
  memberId: 52,
  memberCode: 'HV000052',
  memberName: 'Phạm Quốc Bảo',
  membershipId: 208,
  branchId: 1,
  startAt: '2026-12-01T02:00:00Z',
  endAt: '2026-12-01T03:00:00Z',
  status: 'BOOKED',
  confirmedAt: null,
  cancelledAt: null,
  note: 'Buổi tập chân',
}

const DONE_RESULT: PtSessionCompletionDto = {
  id: 299,
  trainerId: 8,
  memberId: 52,
  membershipId: 208,
  branchId: 1,
  startAt: '2026-12-01T02:00:00Z',
  endAt: '2026-12-01T03:00:00Z',
  status: 'DONE',
  confirmedAt: '2026-12-03T10:00:00Z',
  commissionAmount: 150000,
  remainingSessions: 7,
  membershipStatus: 'ACTIVE',
  activatedMembershipId: null,
  movedSessionIds: [],
  cancelledSessionIds: [],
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

function makeGateway(overrides?: Partial<StaffPtSessionsGateway>): StaffPtSessionsGateway {
  return {
    searchMembers: vi.fn().mockResolvedValue([MEMBER]),
    listMemberPtSessions: vi.fn().mockResolvedValue([UPCOMING_PT]),
    cancelPtSession: vi.fn().mockResolvedValue({
      ...UPCOMING_PT,
      status: 'CANCELLED',
      cancelledAt: '2099-12-03T09:00:00Z',
    }),
    listOverduePtSessions: vi.fn().mockResolvedValue([OVERDUE_PT]),
    confirmPtSession: vi.fn().mockResolvedValue(DONE_RESULT),
    noShowPtSession: vi.fn().mockResolvedValue({
      ...DONE_RESULT,
      status: 'NO_SHOW',
      commissionAmount: null,
    }),
    ...overrides,
  }
}

function renderPage(role: Role, api: StaffPtSessionsGateway = makeGateway()) {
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
          <StaffPtSessionsPage api={api} />
        </AuthContext.Provider>
      </App>,
    ),
  }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('quản lý buổi PT tại quầy và buổi quá hạn M-06 (F9)', () => {
  it('TC-F9.7.1-13d, TC-F9.7.1-04c, TC-F9.3.1-12b: lễ tân xem buổi PT của hội viên, hủy hộ không cần lý do, ẩn tab quá hạn và hiện lỗi hủy sát giờ', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      cancelPtSession: vi
        .fn()
        .mockResolvedValueOnce({ ...UPCOMING_PT, status: 'CANCELLED' })
        .mockRejectedValueOnce(
          problemError(422, 'Chỉ được hủy buổi PT trước giờ bắt đầu ít nhất 12 giờ.'),
        ),
    })
    renderPage('RECEPTIONIST', api)

    expect(screen.queryByRole('tab', { name: 'Buổi PT chưa xác nhận' })).not.toBeInTheDocument()
    expect(api.listOverduePtSessions).not.toHaveBeenCalled()

    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Lê Thị Hoa' }))

    expect(await screen.findByText('Trần Văn Nam')).toBeInTheDocument()
    expect(api.listMemberPtSessions).toHaveBeenCalledWith(47, {})

    await user.click(screen.getByRole('button', { name: 'Hủy hộ buổi PT #301' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))
    expect(api.cancelPtSession).toHaveBeenCalledWith(301)

    await user.click(screen.getByRole('button', { name: 'Hủy hộ buổi PT #301' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))
    expect(
      await screen.findByText('Chỉ được hủy buổi PT trước giờ bắt đầu ít nhất 12 giờ.'),
    ).toBeInTheDocument()
  })

  it('TC-F9.7.1-05b, TC-F9.7.1-06d: quản lý chi nhánh hủy hộ bắt buộc nhập lý do và gửi kèm lý do', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    renderPage('BRANCH_MANAGER', api)

    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000047')
    await user.click(screen.getByRole('button', { name: 'Tìm hội viên' }))
    await user.click(await screen.findByRole('button', { name: 'Chọn Lê Thị Hoa' }))

    await user.click(await screen.findByRole('button', { name: 'Hủy hộ buổi PT #301' }))
    expect(await screen.findByRole('dialog')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Xác nhận hủy buổi PT' }))
    expect(await screen.findByText('Vui lòng nhập lý do hủy buổi PT.')).toBeInTheDocument()
    expect(api.cancelPtSession).not.toHaveBeenCalled()

    await user.type(screen.getByLabelText('Lý do hủy'), 'Huấn luyện viên bận đột xuất')
    await user.click(screen.getByRole('button', { name: 'Xác nhận hủy buổi PT' }))

    await waitFor(() =>
      expect(api.cancelPtSession).toHaveBeenCalledWith(301, 'Huấn luyện viên bận đột xuất'),
    )
    expect(await screen.findByText(/Đã hủy buổi PT/)).toBeInTheDocument()
  })

  it('TC-F9.3.1-11c, TC-F9.3.1-01d, TC-F9.3.1-08f: quản lý mở tab Buổi PT chưa xác nhận và bấm Đã diễn ra / Hội viên vắng', async () => {
    const user = userEvent.setup()
    const listOverdue = vi
      .fn()
      .mockResolvedValueOnce([OVERDUE_PT])
      .mockResolvedValueOnce([{ ...OVERDUE_PT, id: 300 }])
      .mockResolvedValueOnce([])
    const api = makeGateway({ listOverduePtSessions: listOverdue })
    renderPage('BRANCH_MANAGER', api)

    await user.click(screen.getByRole('tab', { name: 'Buổi PT chưa xác nhận' }))
    expect(await screen.findByText('Phạm Quốc Bảo')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Đã diễn ra' }))
    expect(api.confirmPtSession).not.toHaveBeenCalled()
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }))
    expect(api.confirmPtSession).toHaveBeenCalledWith(299)
    expect(await screen.findByText(/Còn 7 buổi \(Đang hoạt động\)\./)).toBeInTheDocument()

    await user.click(await screen.findByRole('button', { name: 'Hội viên vắng' }))
    expect(api.noShowPtSession).not.toHaveBeenCalled()
    await user.click(await screen.findByRole('button', { name: 'Ghi vắng' }))
    expect(api.noShowPtSession).toHaveBeenCalledWith(300)
    expect(await screen.findByText(/vắng mặt.*Còn 7 buổi/i)).toBeInTheDocument()
  })
})
