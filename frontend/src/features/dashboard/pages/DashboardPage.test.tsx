import { App } from 'antd'
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, type AuthContextValue } from '../../../auth/AuthContext'
import { ROLES, type Role } from '../../../auth/roles'
import { BranchContext } from '../../../hooks/useSelectedBranch'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { menuForRole } from '../../../layouts/staff-menu'
import { canOpen } from '../../../routes/route-access'
import { http } from '../../../services/http'
import { checkinsApi } from '../../checkins/api/checkins'
import type { MembersGateway, MemberSummary } from '../../members/types/member'
import { mockPackagesApi } from '../../packages/api/mock-packages'
import { SellPackagePage } from '../../packages/pages/SellPackagePage'
import type { PackageSalesGateway } from '../../packages/types/sale'
import type {
  DashboardBranch,
  DashboardGateway,
  DashboardStats,
  ExpiringMembership,
  HourlyCheckin,
  LatestCheckin,
} from '../types/dashboard'
import { DASHBOARD_REFRESH_INTERVAL_MS, DashboardPage } from './DashboardPage'

const sampleBranches: DashboardBranch[] = [
  { id: 1, code: 'CN01', name: 'Chi nhánh Bách Khoa', status: 'ACTIVE' },
  { id: 2, code: 'CN02', name: 'Chi nhánh Cầu Giấy', status: 'ACTIVE' },
]

function axiosProblem(status: number, detail: string) {
  const error = new AxiosError('Request failed')
  error.response = {
    status,
    data: { detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return error
}

function makeAuthValue(role: Role): AuthContextValue {
  return {
    status: 'authenticated',
    user: { email: `${role.toLowerCase()}@gym.local`, role },
    sessionError: null,
    login: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
    retrySession: vi.fn(),
    completePasswordChange: vi.fn(),
  }
}

const sampleStats: DashboardStats = {
  currentlyInGym: 7,
  todayCheckinCount: 15,
  todayRevenue: 2170000,
  cashRevenue: 50000,
  transferRevenue: 2120000,
  expiringPackagesCount: 4,
}

const sampleHourly: HourlyCheckin[] = [
  { hour: '06:00', count: 2 },
  { hour: '07:00', count: 0 },
  { hour: '18:00', count: 5 },
  { hour: '21:00', count: 0 },
]

const sampleExpiring: ExpiringMembership[] = [
  {
    membershipId: 78,
    memberId: 15,
    memberCode: 'HV000015',
    fullName: 'Trần Thị Mai',
    phone: '0987654321',
    hasAvatar: false,
    packageName: 'Gói Tập 10 Buổi',
    packageType: 'SESSION',
    endDate: '2026-12-10',
    daysRemaining: 19,
    remainingSessions: 0,
    warningReason: 'LOW_SESSIONS',
  },
  {
    membershipId: 79,
    memberId: 16,
    memberCode: 'HV000016',
    fullName: 'Nguyễn Văn An',
    phone: '0912345678',
    hasAvatar: false,
    packageName: 'Gói Hội Viên 1 Tháng',
    packageType: 'TIME',
    endDate: '2026-11-24',
    daysRemaining: 3,
    remainingSessions: null,
    warningReason: 'EXPIRING_DATE',
  },
]

const sampleLatestCheckins: LatestCheckin[] = [
  {
    checkinId: 345,
    memberId: 15,
    memberCode: 'HV000015',
    fullName: 'Trần Thị Mai',
    hasAvatar: true,
    packageName: 'Gói Tiêu Chuẩn 1 Tháng',
    packageType: 'TIME',
    method: 'MANUAL',
    checkedInAt: '2026-11-21T02:50:00Z', // 09:50 Asia/Ho_Chi_Minh
    checkedOutAt: null,
    durationMinutes: null,
    status: 'CHECKED_IN',
  },
  {
    checkinId: 344,
    memberId: 16,
    memberCode: 'HV000016',
    fullName: 'Nguyễn Văn An',
    hasAvatar: false,
    packageName: 'Gói 10 Buổi',
    packageType: 'SESSION',
    method: 'FACE',
    checkedInAt: '2026-11-21T02:00:00Z', // 09:00 Asia/Ho_Chi_Minh
    checkedOutAt: '2026-11-21T02:45:00Z',
    durationMinutes: 45,
    status: 'CHECKED_OUT',
  },
]

function createDashboardStub(overrides: Partial<DashboardGateway> = {}): DashboardGateway {
  return {
    branches: vi.fn().mockResolvedValue(sampleBranches),
    stats: vi.fn().mockResolvedValue(sampleStats),
    hourlyCheckins: vi.fn().mockResolvedValue(sampleHourly),
    expiringMemberships: vi.fn().mockResolvedValue(sampleExpiring),
    latestCheckins: vi.fn().mockResolvedValue(sampleLatestCheckins),
    ...overrides,
  }
}

function createSellPackageDeps() {
  const mai: MemberSummary = {
    id: 15,
    memberCode: 'HV000015',
    fullName: 'Trần Thị Mai',
    phone: '0987654321',
    email: null,
    status: 'ACTIVE',
    homeBranchId: 1,
    hasAvatar: false,
  }
  const members: Pick<MembersGateway, 'list'> = {
    list: vi.fn().mockImplementation(async (query) => {
      const matches =
        !query.keyword ||
        mai.memberCode.toLowerCase() === query.keyword.trim().toLowerCase() ||
        mai.fullName.toLowerCase().includes(query.keyword.trim().toLowerCase())
      const content = matches ? [mai] : []
      return {
        content,
        page: 0,
        size: 10,
        totalElements: content.length,
        totalPages: content.length > 0 ? 1 : 0,
      }
    }),
  }
  const sales: PackageSalesGateway = {
    listMemberships: vi.fn().mockResolvedValue([
      {
        id: 78,
        packageId: 3,
        packageName: 'Gói Tập 10 Buổi',
        packageType: 'SESSION',
        branchId: 1,
        status: 'ACTIVE',
        startDate: '2026-10-12',
        endDate: '2026-12-10',
        totalSessions: 10,
        remainingSessions: 0,
        renewalStartDate: '2026-11-21',
      },
    ]),
    createInvoice: vi.fn().mockResolvedValue({
      invoiceId: 188,
      invoiceCode: 'HD000188',
      membershipId: 177,
      memberId: 15,
      packageId: 3,
      packageName: 'Gói 10 buổi',
      subtotal: 650000,
      discount: 0,
      total: 650000,
      status: 'PENDING',
      membershipStatus: 'PENDING',
      startDate: '2026-11-21',
      endDate: '2027-01-19',
    }),
  }
  return { members, packages: mockPackagesApi, sales }
}

function deferred<T>() {
  let resolve!: (value: T) => void
  let reject!: (reason: unknown) => void
  const promise = new Promise<T>((res, rej) => {
    resolve = res
    reject = rej
  })
  return { promise, resolve, reject }
}

function makeBranchContext(branchId: number | null) {
  return {
    branchId,
    branches: [],
    owner: true,
    isChain: branchId === null,
    loading: false,
    needsSingleBranch: () => branchId === null,
    selectBranch: () => {},
    reload: () => {},
  }
}

function renderDashboard({
  role = 'RECEPTIONIST',
  api = createDashboardStub(),
  loadAvatar = vi.fn().mockResolvedValue(new Blob(['img'], { type: 'image/png' })),
  sellDeps = createSellPackageDeps(),
  selectedBranchId = null,
  withBranchSwitcher = false,
  refreshIntervalMs = DASHBOARD_REFRESH_INTERVAL_MS,
}: {
  role?: Role
  api?: DashboardGateway
  loadAvatar?: (memberId: number) => Promise<Blob>
  sellDeps?: ReturnType<typeof createSellPackageDeps>
  selectedBranchId?: number | null
  withBranchSwitcher?: boolean
  refreshIntervalMs?: number
} = {}) {
  const routes = (
    <Routes>
      <Route
        path="/dashboard"
        element={
          <DashboardPage api={api} loadAvatar={loadAvatar} refreshIntervalMs={refreshIntervalMs} />
        }
      />
      <Route
        path="/ban-goi"
        element={
          <SellPackagePage
            members={sellDeps.members}
            packages={sellDeps.packages}
            sales={sellDeps.sales}
          />
        }
      />
    </Routes>
  )

  const content = withBranchSwitcher ? (
    <BranchProvider>
      <BranchSwitcher />
      {routes}
    </BranchProvider>
  ) : role === 'SUPER_ADMIN' ? (
    <BranchContext.Provider value={makeBranchContext(selectedBranchId)}>
      {routes}
    </BranchContext.Provider>
  ) : (
    routes
  )

  return {
    api,
    loadAvatar,
    sellDeps,
    ...render(
      <AuthContext.Provider value={makeAuthValue(role)}>
        <MemoryRouter initialEntries={['/dashboard']}>
          <App>{content}</App>
        </MemoryRouter>
      </AuthContext.Provider>,
    ),
  }
}

describe('DashboardPage (F6 – S2-12.2)', () => {
  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('TC-F6.1.1-03b: KB1 – lễ tân mở dashboard không thấy ô chọn chi nhánh, tự gọi 4 API không kèm branchId và hiển thị nguyên 4 chỉ số KPI gồm doanh thu tách tiền mặt/chuyển khoản', async () => {
    const api = createDashboardStub()
    renderDashboard({ role: 'RECEPTIONIST', api })

    await waitFor(() => expect(api.stats).toHaveBeenCalledWith(undefined))
    expect(api.branches).not.toHaveBeenCalled()
    expect(api.hourlyCheckins).toHaveBeenCalledWith(undefined)
    expect(api.expiringMemberships).toHaveBeenCalledWith({ branchId: undefined, limit: 10 })
    expect(api.latestCheckins).toHaveBeenCalledWith({ branchId: undefined, limit: 10 })

    expect(screen.queryByLabelText(/Chọn chi nhánh/i)).not.toBeInTheDocument()

    const currentlyCard = screen.getByTestId('kpi-currently-in-gym')
    expect(within(currentlyCard).getByText('7')).toBeInTheDocument()

    const checkinsCard = screen.getByTestId('kpi-today-checkins')
    expect(within(checkinsCard).getByText('15')).toBeInTheDocument()

    const revenueCard = screen.getByTestId('kpi-today-revenue')
    expect(revenueCard).toHaveTextContent(/2\.170\.000/)
    expect(revenueCard).toHaveTextContent(/Tiền mặt/i)
    expect(revenueCard).toHaveTextContent(/50\.000/)
    expect(revenueCard).toHaveTextContent(/\(2,3%\)/)
    expect(revenueCard).toHaveTextContent(/Chuyển khoản/i)
    expect(revenueCard).toHaveTextContent(/2\.120\.000/)
    expect(revenueCard).toHaveTextContent(/\(97,7%\)/)

    const expiringCard = screen.getByTestId('kpi-expiring-packages')
    expect(within(expiringCard).getByText('4')).toBeInTheDocument()
  })

  it('TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn chi nhánh chung trên thanh trên; đang chọn Toàn chuỗi thì nhắc và chưa gọi API, chọn CN02 hoặc chi nhánh INACTIVE thì tự gọi đủ 4 API kèm branchId', async () => {
    vi.spyOn(http, 'get').mockResolvedValue({
      data: [
        ...sampleBranches,
        { id: 5, code: 'CN05', name: 'Chi nhánh Đống Đa', status: 'INACTIVE' },
      ],
    })
    const api = createDashboardStub()
    renderDashboard({ role: 'SUPER_ADMIN', api, withBranchSwitcher: true })

    expect(
      await screen.findByText('Chọn một chi nhánh trên thanh trên để xem trang này.'),
    ).toBeInTheDocument()
    expect(api.branches).not.toHaveBeenCalled()
    expect(api.stats).not.toHaveBeenCalled()
    expect(api.hourlyCheckins).not.toHaveBeenCalled()
    expect(api.expiringMemberships).not.toHaveBeenCalled()
    expect(api.latestCheckins).not.toHaveBeenCalled()

    await screen.findByRole('option', { name: 'Chi nhánh Cầu Giấy (CN02)' })
    fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
      target: { value: '2' },
    })

    await waitFor(() => expect(api.stats).toHaveBeenCalledWith(2))
    expect(api.hourlyCheckins).toHaveBeenCalledWith(2)
    expect(api.expiringMemberships).toHaveBeenCalledWith({ branchId: 2, limit: 10 })
    expect(api.latestCheckins).toHaveBeenCalledWith({ branchId: 2, limit: 10 })

    fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
      target: { value: '5' },
    })

    await waitFor(() => expect(api.stats).toHaveBeenCalledWith(5))
    expect(api.hourlyCheckins).toHaveBeenCalledWith(5)
    expect(api.expiringMemberships).toHaveBeenCalledWith({ branchId: 5, limit: 10 })
    expect(api.latestCheckins).toHaveBeenCalledWith({ branchId: 5, limit: 10 })
  })

  it('TC-F6.2.1-01b: KB1 – biểu đồ cột theo giờ bằng div/CSS hiển thị đủ mọi khung API trả kể cả khung 0 lượt', async () => {
    renderDashboard({ role: 'BRANCH_MANAGER' })

    const chart = await screen.findByTestId('hourly-checkin-chart')
    expect(within(chart).getByTestId('hour-bar-06:00')).toHaveTextContent('06:00')
    expect(within(chart).getByTestId('hour-bar-06:00')).toHaveTextContent('2')

    const zeroBar07 = within(chart).getByTestId('hour-bar-07:00')
    expect(zeroBar07).toHaveTextContent('07:00')
    expect(zeroBar07).toHaveTextContent('0')

    expect(within(chart).getByTestId('hour-bar-18:00')).toHaveTextContent('5')
    expect(within(chart).getByTestId('hour-bar-21:00')).toHaveTextContent('0')
  })

  it('TC-F6.4.1-06a: KB1 – bảng gói sắp hết hiển thị đúng lý do, số ngày, số buổi gói SESSION, ghim cột nút bên phải và bấm Gia hạn mở trang bán gói thật kèm hội viên chọn sẵn', async () => {
    const user = userEvent.setup()
    const { sellDeps } = renderDashboard({ role: 'RECEPTIONIST' })

    const expiringSection = await screen.findByTestId('expiring-memberships-section')
    expect(within(expiringSection).getByText('Sắp hết buổi')).toBeInTheDocument()
    expect(within(expiringSection).getByText('Sắp hết hạn')).toBeInTheDocument()
    expect(within(expiringSection).getByText(/Còn 19 ngày/i)).toBeInTheDocument()
    expect(within(expiringSection).getByText(/Còn 0 buổi/i)).toBeInTheDocument()
    expect(within(expiringSection).getByText(/Còn 3 ngày/i)).toBeInTheDocument()

    const renewBtn = within(expiringSection).getByRole('button', {
      name: /Gia hạn cho Trần Thị Mai/i,
    })
    expect(renewBtn.closest('.ant-table-cell-fix-end')).not.toBeNull()
    expect(within(expiringSection).getByRole('columnheader', { name: 'Thao tác' })).toHaveClass(
      'ant-table-cell-fix-end',
    )

    await user.click(renewBtn)

    expect(
      await screen.findByRole('heading', { name: 'Bán và gia hạn gói tập' }),
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Tìm hội viên')).toHaveValue('HV000015')
    await waitFor(() =>
      expect(sellDeps.members.list).toHaveBeenCalledWith({
        page: 0,
        size: 10,
        status: 'ACTIVE',
        keyword: 'HV000015',
      }),
    )
    await waitFor(() => expect(sellDeps.sales.listMemberships).toHaveBeenCalledWith(15))
    expect(await screen.findByRole('button', { name: 'Chọn HV000015' })).toHaveTextContent(
      'Đang chọn',
    )
    expect(await screen.findByText('Gói Tập 10 Buổi')).toBeInTheDocument()

    await user.click(await screen.findByRole('button', { name: 'Chọn gói SESSION-10' }))
    expect(screen.getByText('Gia hạn nối tiếp')).toBeInTheDocument()
    expect(screen.getByText(/Ngày bắt đầu dự kiến: 21\/11\/2026/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Tạo hóa đơn/ }))
    await waitFor(() =>
      expect(sellDeps.sales.createInvoice).toHaveBeenCalledWith({
        memberId: 15,
        items: [{ itemType: 'PACKAGE', packageId: 3 }],
      }),
    )
    expect(await screen.findByText('HD000188')).toBeInTheDocument()
  })

  it('TC-F6.5.1-01b, TC-F6.5.1-02a: KB1 – bảng lượt check-in mới nhất hiển thị giờ VN, ảnh chỉ tải khi hasAvatar=true, tag Đang tập / Đã về và check-out nhanh gọi checkinsApi.checkout rồi tải lại dashboard', async () => {
    const user = userEvent.setup()
    const api = createDashboardStub()
    const loadAvatar = vi.fn().mockResolvedValue(new Blob(['img'], { type: 'image/png' }))
    const checkoutSpy = vi.spyOn(checkinsApi, 'checkout').mockResolvedValue({
      checkinId: 345,
      checkedOutAt: '2026-11-21T03:35:00Z',
      durationMinutes: 45,
      message: 'Check-out thành công. Hẹn gặp lại quý hội viên!',
    })

    renderDashboard({ role: 'RECEPTIONIST', api, loadAvatar })

    const latestSection = await screen.findByTestId('latest-checkins-section')
    expect(within(latestSection).getByText('09:50')).toBeInTheDocument()
    expect(within(latestSection).getByText('09:00')).toBeInTheDocument()
    expect(within(latestSection).getByText('Đang tập')).toBeInTheDocument()
    expect(within(latestSection).getByText('Đã về')).toBeInTheDocument()
    expect(within(latestSection).getByText(/45 phút/i)).toBeInTheDocument()

    await waitFor(() => expect(loadAvatar).toHaveBeenCalledWith(15))
    expect(loadAvatar).not.toHaveBeenCalledWith(16)

    const checkoutBtn = within(latestSection).getByRole('button', {
      name: /Check-out nhanh cho Trần Thị Mai/i,
    })
    expect(checkoutBtn.closest('.ant-table-cell-fix-end')).not.toBeNull()
    expect(within(latestSection).getByRole('columnheader', { name: 'Thao tác' })).toHaveClass(
      'ant-table-cell-fix-end',
    )
    await user.click(checkoutBtn)

    await waitFor(() => expect(checkoutSpy).toHaveBeenCalledWith(345))
    await waitFor(() => expect(api.stats).toHaveBeenCalledTimes(2))
    expect(api.latestCheckins).toHaveBeenCalledTimes(2)
    expect(await screen.findByTestId('checkout-notice')).toHaveTextContent(/Check-out thành công/i)
  })

  it('TC-F6.5.1-02b, TC-F6.4.1-06b: E1 – check-out nhanh lỗi hiện đúng câu detail của API; chủ chuỗi không thấy nút check-out nhanh và nút gia hạn', async () => {
    const user = userEvent.setup()
    vi.spyOn(checkinsApi, 'checkout').mockRejectedValue(
      axiosProblem(404, 'Hội viên không có lượt tập nào đang diễn ra cần check-out.'),
    )

    const { unmount } = renderDashboard({ role: 'BRANCH_MANAGER' })
    const latestSection = await screen.findByTestId('latest-checkins-section')
    const checkoutBtn = await within(latestSection).findByRole('button', {
      name: /Check-out nhanh cho Trần Thị Mai/i,
    })
    await user.click(checkoutBtn)
    expect(await screen.findByTestId('checkout-notice')).toHaveTextContent(
      'Hội viên không có lượt tập nào đang diễn ra cần check-out.',
    )
    unmount()

    const adminApi = createDashboardStub()
    renderDashboard({ role: 'SUPER_ADMIN', api: adminApi, selectedBranchId: 1 })

    const adminLatest = await screen.findByTestId('latest-checkins-section')
    await waitFor(() => expect(within(adminLatest).getByText('Đang tập')).toBeInTheDocument())
    expect(
      within(adminLatest).queryByRole('button', { name: /Check-out/i }),
    ).not.toBeInTheDocument()

    const adminExpiring = screen.getByTestId('expiring-memberships-section')
    expect(
      within(adminExpiring).queryByRole('button', { name: /Gia hạn/i }),
    ).not.toBeInTheDocument()
  })

  it('TC-F6.1.1-02c: E1 – lỗi một API khi chưa có số liệu thì ẩn cả 4 ô KPI, không hiện số 0 giả, bấm Thử lại thì tải thành công', async () => {
    const user = userEvent.setup()
    const statsMock = vi
      .fn()
      .mockRejectedValueOnce(axiosProblem(404, 'Không tìm thấy chi nhánh.'))
      .mockResolvedValueOnce(sampleStats)
    const api = createDashboardStub({ stats: statsMock })

    renderDashboard({ role: 'RECEPTIONIST', api })

    expect(await screen.findByText('Không tìm thấy chi nhánh.')).toBeInTheDocument()
    expect(screen.queryByTestId('kpi-currently-in-gym')).not.toBeInTheDocument()
    expect(screen.queryByTestId('kpi-today-checkins')).not.toBeInTheDocument()
    expect(screen.queryByTestId('kpi-today-revenue')).not.toBeInTheDocument()
    expect(screen.queryByTestId('kpi-expiring-packages')).not.toBeInTheDocument()
    expect(screen.queryByText(/0\s*₫/)).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Thử lại/i }))

    await waitFor(() => expect(statsMock).toHaveBeenCalledTimes(2))
    expect(await screen.findByTestId('kpi-currently-in-gym')).toHaveTextContent('7')
  })

  it('TC-F6.1.1-01e: tự tải lại âm thầm mỗi 30 giây không làm nháy màn hình và dừng khi tab bị ẩn', async () => {
    vi.useFakeTimers()
    const secondStats = deferred<DashboardStats>()
    const statsMock = vi
      .fn()
      .mockResolvedValueOnce(sampleStats)
      .mockImplementationOnce(() => secondStats.promise)
      .mockResolvedValueOnce({ ...sampleStats, currentlyInGym: 11 })
    const api = createDashboardStub({ stats: statsMock })

    let visibility: DocumentVisibilityState = 'visible'
    Object.defineProperty(document, 'visibilityState', {
      configurable: true,
      get: () => visibility,
    })

    renderDashboard({ role: 'RECEPTIONIST', api })
    await act(async () => {
      await Promise.resolve()
    })

    expect(screen.getByTestId('kpi-currently-in-gym')).toHaveTextContent('7')
    expect(statsMock).toHaveBeenCalledTimes(1)

    await act(async () => {
      vi.advanceTimersByTime(DASHBOARD_REFRESH_INTERVAL_MS)
      await Promise.resolve()
    })
    expect(statsMock).toHaveBeenCalledTimes(2)
    // Đang tự tải lại nền vẫn giữ nguyên số liệu hiện tại, không làm nháy về skeleton.
    expect(screen.getByTestId('kpi-currently-in-gym')).toHaveTextContent('7')

    await act(async () => {
      secondStats.resolve({ ...sampleStats, currentlyInGym: 9 })
      await Promise.resolve()
    })
    expect(screen.getByTestId('kpi-currently-in-gym')).toHaveTextContent('9')

    // Ẩn tab -> dừng tự tải lại.
    visibility = 'hidden'
    await act(async () => {
      document.dispatchEvent(new Event('visibilitychange'))
      vi.advanceTimersByTime(DASHBOARD_REFRESH_INTERVAL_MS * 2)
      await Promise.resolve()
    })
    expect(statsMock).toHaveBeenCalledTimes(2)

    // Hiện tab lại -> tiếp tục tự tải lại theo chu kỳ 30 giây.
    visibility = 'visible'
    await act(async () => {
      document.dispatchEvent(new Event('visibilitychange'))
      vi.advanceTimersByTime(DASHBOARD_REFRESH_INTERVAL_MS)
      await Promise.resolve()
    })
    expect(statsMock).toHaveBeenCalledTimes(3)
    expect(screen.getByTestId('kpi-currently-in-gym')).toHaveTextContent('11')
  })

  it('TC-F6.5.1-02c: giữ nút Check-out khóa tới khi bảng tải lại xong để không gửi check-out trùng lần hai', async () => {
    const user = userEvent.setup()
    const reloadLatest = deferred<LatestCheckin[]>()
    const latestMock = vi
      .fn()
      .mockResolvedValueOnce(sampleLatestCheckins)
      .mockImplementationOnce(() => reloadLatest.promise)
    const api = createDashboardStub({ latestCheckins: latestMock })
    const checkoutSpy = vi.spyOn(checkinsApi, 'checkout').mockResolvedValue({
      checkinId: 345,
      checkedOutAt: '2026-11-21T03:35:00Z',
      durationMinutes: 45,
      message: 'Check-out thành công. Hẹn gặp lại quý hội viên!',
    })

    renderDashboard({ role: 'RECEPTIONIST', api })

    const latestSection = await screen.findByTestId('latest-checkins-section')
    const checkoutBtn = within(latestSection).getByRole('button', {
      name: /Check-out nhanh cho Trần Thị Mai/i,
    })
    await user.click(checkoutBtn)

    await waitFor(() => expect(checkoutSpy).toHaveBeenCalledOnce())
    await waitFor(() => expect(latestMock).toHaveBeenCalledTimes(2))
    expect(await screen.findByTestId('checkout-notice')).toHaveTextContent(/Check-out thành công/i)

    // API check-out đã xong nhưng bảng vẫn đang tải lại -> nút vẫn phải khóa.
    expect(checkoutBtn).toBeDisabled()
    fireEvent.click(checkoutBtn)
    expect(checkoutSpy).toHaveBeenCalledOnce()

    await act(async () => {
      reloadLatest.resolve([
        {
          ...sampleLatestCheckins[0],
          status: 'CHECKED_OUT',
          checkedOutAt: '2026-11-21T03:35:00Z',
          durationMinutes: 45,
        },
        sampleLatestCheckins[1],
      ])
    })

    await waitFor(() =>
      expect(
        within(latestSection).queryByRole('button', { name: /Check-out nhanh cho Trần Thị Mai/i }),
      ).not.toBeInTheDocument(),
    )
  })

  it('TC-F6.1.1-04b: S3 – route /dashboard và menu Dashboard (F6) mở đúng cho RECEPTIONIST, BRANCH_MANAGER, SUPER_ADMIN', () => {
    const allowed: Role[] = ['RECEPTIONIST', 'BRANCH_MANAGER', 'SUPER_ADMIN']
    for (const role of ROLES) {
      expect(canOpen(role, '/dashboard')).toBe(allowed.includes(role))
    }

    for (const role of allowed) {
      const item = menuForRole(role).find((entry) => entry.path === '/dashboard')
      expect(item?.ready).toBe(true)
    }

    expect(menuForRole('TRAINER').some((entry) => entry.path === '/dashboard')).toBe(false)
    expect(menuForRole('MEMBER').some((entry) => entry.path === '/dashboard')).toBe(false)
  })

  it('TC-F6.3.1-02a: doanh thu bằng 0 hiển thị dấu — cho tỷ lệ tiền mặt và chuyển khoản', async () => {
    const api = createDashboardStub({
      stats: vi.fn().mockResolvedValue({
        ...sampleStats,
        todayRevenue: 0,
        cashRevenue: 0,
        transferRevenue: 0,
      }),
    })
    renderDashboard({ role: 'RECEPTIONIST', api })

    const revenueCard = await screen.findByTestId('kpi-today-revenue')
    expect(revenueCard).toHaveTextContent(/Tiền mặt:.*\(—\)/)
    expect(revenueCard).toHaveTextContent(/Chuyển khoản:.*\(—\)/)
  })

  it('TC-F6.4.1-07a: khi số gói sắp hết hạn lớn hơn 10 thì hiện nút Xem thêm và bấm để tải tới 100 dòng khớp ô đếm', async () => {
    const user = userEvent.setup()
    const makeExpiringList = (count: number): ExpiringMembership[] =>
      Array.from({ length: count }, (_, idx) => ({
        membershipId: 100 + idx,
        memberId: 100 + idx,
        memberCode: `HV000${100 + idx}`,
        fullName: `Hội viên ${idx + 1}`,
        phone: `0900000${String(idx).padStart(3, '0')}`,
        hasAvatar: false,
        packageName: 'Gói 1 tháng',
        packageType: 'TIME',
        endDate: '2026-11-24',
        daysRemaining: 3,
        remainingSessions: null,
        warningReason: 'EXPIRING_DATE',
      }))

    const expiringMock = vi
      .fn()
      .mockResolvedValueOnce(makeExpiringList(10))
      .mockResolvedValueOnce(makeExpiringList(25))
    const api = createDashboardStub({
      stats: vi.fn().mockResolvedValue({ ...sampleStats, expiringPackagesCount: 25 }),
      expiringMemberships: expiringMock,
    })

    renderDashboard({ role: 'RECEPTIONIST', api })

    const expiringSection = await screen.findByTestId('expiring-memberships-section')
    expect(within(expiringSection).getByText('Đang hiển thị 10/25 gói')).toBeInTheDocument()
    const loadMoreBtn = within(expiringSection).getByRole('button', { name: 'Xem thêm' })

    await user.click(loadMoreBtn)

    await waitFor(() =>
      expect(expiringMock).toHaveBeenLastCalledWith({ branchId: undefined, limit: 100 }),
    )
    expect(await within(expiringSection).findByText('Hội viên 25')).toBeInTheDocument()
    expect(
      within(expiringSection).queryByRole('button', { name: 'Xem thêm' }),
    ).not.toBeInTheDocument()
  })
})
