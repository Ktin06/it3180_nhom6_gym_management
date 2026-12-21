import { App } from 'antd'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { menuForRole } from '../../../layouts/staff-menu'
import { canOpen } from '../../../routes/route-access'
import { http } from '../../../services/http'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { createMockReportsApi } from '../api/mock-reports'
import { PackageRevenueChart } from '../components/PackageRevenueChart'
import { RetentionReportTable } from '../components/RetentionReportTable'
import type { ReportsGateway } from '../types/reports'
import { ReportsPage } from './ReportsPage'

const BRANCHES: DashboardBranch[] = [
  { id: 1, code: 'CN01', name: 'Cơ sở 1', status: 'ACTIVE' },
  { id: 2, code: 'CN02', name: 'Cơ sở 2', status: 'ACTIVE' },
]

function axiosProblem(status: number, detail: string) {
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

function renderReportsPage(
  role: Role,
  options?: {
    api?: ReportsGateway
    todayVn?: string
    onDownload?: (blob: Blob, filename: string) => void
  },
) {
  const api = options?.api ?? createMockReportsApi()
  if (role === 'SUPER_ADMIN') vi.spyOn(http, 'get').mockResolvedValue({ data: BRANCHES })
  const page = (
    <ReportsPage
      api={api}
      todayVn={options?.todayVn ?? '2026-12-02'}
      onDownload={options?.onDownload}
    />
  )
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
          {role === 'SUPER_ADMIN' ? (
            <BranchProvider>
              <BranchSwitcher />
              {page}
            </BranchProvider>
          ) : (
            page
          )}
        </AuthContext.Provider>
      </App>,
    ),
  }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('màn hình báo cáo nâng cao M-16 (F16)', () => {
  it('TC-F16.1.2-03b: lễ tân không có mục Báo cáo trong menu và bị chặn khi mở trực tiếp', () => {
    expect(canOpen('RECEPTIONIST', '/bao-cao')).toBe(false)
    expect(menuForRole('RECEPTIONIST').some((item) => item.path === '/bao-cao')).toBe(false)

    const api = createMockReportsApi()
    const pkgSpy = vi.spyOn(api, 'packages')
    renderReportsPage('RECEPTIONIST', { api })

    expect(screen.getByText(/không có quyền/i)).toBeInTheDocument()
    expect(pkgSpy).not.toHaveBeenCalled()
  })

  it('TC-F16.1.1-08a: biểu đồ cột CSS hiển thị đúng thứ tự doanh thu, nhãn 3.000.000 đ và trạng thái rỗng', () => {
    const { rerender } = render(
      <PackageRevenueChart
        rows={[
          {
            packageId: 7,
            packageCode: 'PT10',
            packageName: 'PT 10 buổi',
            packageType: 'PT',
            quantity: 1,
            grossAmount: 3000000,
            discountAmount: 0,
            revenue: 3000000,
          },
          {
            packageId: 1,
            packageCode: 'GYM1M',
            packageName: 'Gym 1 tháng',
            packageType: 'TIME',
            quantity: 2,
            grossAmount: 1000000,
            discountAmount: 50000,
            revenue: 950000,
          },
        ]}
      />,
    )

    const bars = screen.getAllByTestId(/^package-bar-/)
    expect(bars.map((el) => el.getAttribute('data-testid'))).toEqual([
      'package-bar-PT10',
      'package-bar-GYM1M',
    ])
    expect(screen.getByText('PT 10 buổi')).toBeInTheDocument()
    expect(screen.getByText('3.000.000 đ')).toBeInTheDocument()
    expect(screen.getByText('950.000 đ')).toBeInTheDocument()

    rerender(<PackageRevenueChart rows={[]} />)
    expect(screen.getByText('Không có số liệu trong kỳ đã chọn.')).toBeInTheDocument()
  })

  it('TC-F16.1.1-04b, TC-F16.1.1-07b: hiển thị bảng theo gói, 3 dòng tổng + Tổng cộng và thông báo kỳ rỗng', async () => {
    const api = createMockReportsApi()
    const pkgSpy = vi.spyOn(api, 'packages')
    renderReportsPage('BRANCH_MANAGER', { api, todayVn: '2026-12-02' })

    expect((await screen.findAllByText('PT 10 buổi')).length).toBeGreaterThanOrEqual(2)
    expect(pkgSpy).toHaveBeenCalledWith({
      from: '2026-12-01',
      to: '2026-12-02',
    })
    expect(screen.getByText('4.210.000 đ')).toBeInTheDocument()
    expect(screen.getByText('60.000 đ')).toBeInTheDocument()
    expect(screen.getByText('200.000 đ')).toBeInTheDocument()

    pkgSpy.mockResolvedValueOnce({
      branch: { id: 1, code: 'CN01', name: 'Cơ sở 1' },
      from: '2026-12-01',
      to: '2026-12-02',
      generatedAt: '2026-12-02T03:00:00Z',
      rows: [],
      totals: { packageRevenue: 0, productRevenue: 0, transferFeeRevenue: 0, total: 0 },
    })
    await userEvent.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(await screen.findAllByText('Không có số liệu trong kỳ đã chọn.')).not.toHaveLength(0)
  })

  it('TC-F16.1.2-04b: chặn ngày kết thúc sau hôm nay, ngày bắt đầu sau ngày kết thúc và kỳ quá 366 ngày', async () => {
    const user = userEvent.setup()
    const api = createMockReportsApi()
    const pkgSpy = vi.spyOn(api, 'packages')
    renderReportsPage('BRANCH_MANAGER', { api, todayVn: '2026-12-02' })
    expect((await screen.findAllByText('PT 10 buổi')).length).toBeGreaterThanOrEqual(2)
    pkgSpy.mockClear()

    const fromInput = screen.getByLabelText('Từ ngày')
    const toInput = screen.getByLabelText('Đến ngày')
    const applyBtn = screen.getByRole('button', { name: 'Áp dụng' })

    fireEvent.change(toInput, { target: { value: '2026-12-03' } })
    await user.click(applyBtn)
    expect(await screen.findByText('Ngày kết thúc không được sau hôm nay.')).toBeInTheDocument()
    expect(pkgSpy).not.toHaveBeenCalled()

    fireEvent.change(fromInput, { target: { value: '2026-12-02' } })
    fireEvent.change(toInput, { target: { value: '2026-11-30' } })
    await user.click(applyBtn)
    expect(
      await screen.findByText('Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.'),
    ).toBeInTheDocument()
    expect(pkgSpy).not.toHaveBeenCalled()

    fireEvent.change(fromInput, { target: { value: '2025-12-01' } })
    fireEvent.change(toInput, { target: { value: '2026-12-02' } })
    await user.click(applyBtn)
    expect(await screen.findByText('Kỳ báo cáo tối đa 366 ngày.')).toBeInTheDocument()
    expect(pkgSpy).not.toHaveBeenCalled()

    fireEvent.change(fromInput, { target: { value: '2025-12-02' } })
    fireEvent.change(toInput, { target: { value: '2026-12-02' } })
    await user.click(applyBtn)
    await waitFor(() =>
      expect(pkgSpy).toHaveBeenCalledWith({ from: '2025-12-02', to: '2026-12-02' }),
    )
  })

  it('TC-F16.1.2-01b, TC-F18.8.1-01c: báo cáo mặc định toàn chuỗi và dùng ô chọn chung', async () => {
    const api = createMockReportsApi()
    const pkgSpy = vi.spyOn(api, 'packages')
    renderReportsPage('SUPER_ADMIN', { api })

    expect((await screen.findAllByText('PT 10 buổi')).length).toBeGreaterThanOrEqual(2)
    expect(pkgSpy).toHaveBeenCalledWith({ from: '2026-12-01', to: '2026-12-02' })

    await screen.findByRole('option', { name: 'Cơ sở 2 (CN02)' })
    fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
      target: { value: '2' },
    })

    await waitFor(() =>
      expect(pkgSpy).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 2 })),
    )
  })

  it('TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab huấn luyện viên và theo lớp hiển thị số liệu và dấu — khi null', async () => {
    const user = userEvent.setup()
    renderReportsPage('BRANCH_MANAGER')
    expect((await screen.findAllByText('PT 10 buổi')).length).toBeGreaterThanOrEqual(2)

    await user.click(screen.getByRole('tab', { name: 'Theo huấn luyện viên' }))
    expect(await screen.findByText('Trần Văn An')).toBeInTheDocument()
    expect(screen.getByText('150.000 đ')).toBeInTheDocument()

    await user.click(screen.getByRole('tab', { name: 'Theo lớp' }))
    expect(await screen.findByText('Yoga')).toBeInTheDocument()
    expect(screen.getByText('75,0%')).toBeInTheDocument()
    expect(screen.getByText('90,0%')).toBeInTheDocument()
    expect(screen.getByText('Boxing')).toBeInTheDocument()
    expect(screen.getAllByText('—').length).toBeGreaterThanOrEqual(1)
  })

  it('TC-F16.4.1-08b, TC-F16.4.1-09b: bảng giữ chân hiện ghi chú khi pendingWindow=true và ẩn khi false', () => {
    const { rerender } = render(
      <RetentionReportTable
        data={{
          branch: { id: 1, code: 'CN01', name: 'CN01' },
          from: '2026-11-01',
          to: '2026-11-30',
          generatedAt: '2026-12-02T03:00:00Z',
          renewalWindowDays: 30,
          pendingWindow: true,
          rows: [
            { packageType: 'TIME', expired: 4, renewed: 3, rate: 75.0 },
            { packageType: 'SESSION', expired: 0, renewed: 0, rate: null },
            { packageType: 'PT', expired: 2, renewed: 1, rate: 50.0 },
          ],
          total: { expired: 6, renewed: 4, rate: 66.7 },
        }}
      />,
    )

    expect(
      screen.getByText(
        'Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn, tỷ lệ của kỳ này có thể còn tăng.',
      ),
    ).toBeInTheDocument()
    expect(screen.getByText('66,7%')).toBeInTheDocument()
    expect(screen.getByText('—')).toBeInTheDocument()

    rerender(
      <RetentionReportTable
        data={{
          branch: { id: 1, code: 'CN01', name: 'CN01' },
          from: '2026-10-01',
          to: '2026-10-31',
          generatedAt: '2026-12-02T03:00:00Z',
          renewalWindowDays: 30,
          pendingWindow: false,
          rows: [
            { packageType: 'TIME', expired: 0, renewed: 0, rate: null },
            { packageType: 'SESSION', expired: 0, renewed: 0, rate: null },
            { packageType: 'PT', expired: 0, renewed: 0, rate: null },
          ],
          total: { expired: 0, renewed: 0, rate: null },
        }}
      />,
    )

    expect(
      screen.queryByText(/Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn/),
    ).not.toBeInTheDocument()
  })

  it('TC-F16.5.1-01d: nút Xuất Excel và Xuất PDF gọi đúng loại tab đang xem và hiển thị lỗi khi thất bại', async () => {
    const user = userEvent.setup()
    const api = createMockReportsApi()
    const exportSpy = vi.spyOn(api, 'exportReport')
    const onDownload = vi.fn()

    renderReportsPage('BRANCH_MANAGER', { api, onDownload })
    expect((await screen.findAllByText('PT 10 buổi')).length).toBeGreaterThanOrEqual(2)

    await user.click(screen.getByRole('tab', { name: 'Tỷ lệ giữ chân' }))
    expect(await screen.findByText('Tất cả loại gói')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Xuất Excel/ }))
    await waitFor(() =>
      expect(exportSpy).toHaveBeenCalledWith('retention', 'xlsx', {
        from: '2026-12-01',
        to: '2026-12-02',
      }),
    )
    expect(onDownload).toHaveBeenCalledOnce()

    exportSpy.mockRejectedValueOnce(axiosProblem(422, 'Kỳ báo cáo tối đa 366 ngày.'))
    await user.click(screen.getByRole('button', { name: /Xuất PDF/ }))
    expect(await screen.findByText('Kỳ báo cáo tối đa 366 ngày.')).toBeInTheDocument()
  })

  it('TC-F16.4.1-10a: dòng tổng Tỷ lệ giữ chân hiện nhãn Tất cả loại gói và tỷ lệ in đậm khi API bỏ khóa packageType', async () => {
    const user = userEvent.setup()
    renderReportsPage('BRANCH_MANAGER')

    await user.click(screen.getByRole('tab', { name: 'Tỷ lệ giữ chân' }))

    const totalLabel = await screen.findByText('Tất cả loại gói')
    expect(totalLabel.closest('strong')).not.toBeNull()
    expect(screen.getByText('66,7%').closest('strong')).not.toBeNull()
    expect(screen.getByText('75,0%').closest('strong')).toBeNull()
  })

  it('TC-F16.1.1-04c, TC-F16.1.1-07c: kỳ chỉ bán hàng hoặc chuyển nhượng không hiện câu Không có số liệu và vẫn hiện đúng tổng tiền', async () => {
    const api = createMockReportsApi()
    vi.spyOn(api, 'packages').mockResolvedValueOnce({
      branch: { id: 1, code: 'CN01', name: 'Cơ sở 1' },
      from: '2026-12-01',
      to: '2026-12-02',
      generatedAt: '2026-12-02T03:00:00Z',
      rows: [],
      totals: {
        packageRevenue: 0,
        productRevenue: 60000,
        transferFeeRevenue: 0,
        total: 60000,
      },
    })

    renderReportsPage('BRANCH_MANAGER', { api, todayVn: '2026-12-02' })

    expect(await screen.findByText('Không bán gói tập nào trong kỳ đã chọn.')).toBeInTheDocument()
    expect(screen.getByText('Không có doanh thu gói tập trong kỳ đã chọn.')).toBeInTheDocument()
    expect(screen.queryByText('Không có số liệu trong kỳ đã chọn.')).not.toBeInTheDocument()
    expect(screen.getAllByText('60.000 đ')).toHaveLength(2)
  })

  it('TC-F16.1.2-05b: tải báo cáo lỗi (lần đầu hoặc khi tải lại) ẩn bảng, biểu đồ và không hiện 0 đ giả', async () => {
    const user = userEvent.setup()
    const api = createMockReportsApi()
    const pkgSpy = vi
      .spyOn(api, 'packages')
      .mockRejectedValueOnce(axiosProblem(500, 'Không tải được báo cáo theo gói.'))
      .mockResolvedValueOnce({
        branch: { id: 1, code: 'CN01', name: 'Cơ sở 1' },
        from: '2026-12-01',
        to: '2026-12-02',
        generatedAt: '2026-12-02T03:00:00Z',
        rows: [
          {
            packageId: 1,
            packageCode: 'GYM1M',
            packageName: 'Gym 1 tháng',
            packageType: 'TIME',
            quantity: 1,
            grossAmount: 500000,
            discountAmount: 0,
            revenue: 500000,
          },
        ],
        totals: { packageRevenue: 500000, productRevenue: 0, transferFeeRevenue: 0, total: 500000 },
      })
      .mockRejectedValueOnce(axiosProblem(503, 'Dịch vụ báo cáo tạm gián đoạn.'))

    renderReportsPage('BRANCH_MANAGER', { api, todayVn: '2026-12-02' })

    expect(await screen.findByText('Không tải được báo cáo theo gói.')).toBeInTheDocument()
    expect(screen.queryByLabelText('Tổng doanh thu theo loại')).not.toBeInTheDocument()
    expect(screen.queryByText(/0 đ/)).not.toBeInTheDocument()
    expect(screen.queryByText('Không có số liệu trong kỳ đã chọn.')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    expect((await screen.findAllByText('Gym 1 tháng')).length).toBeGreaterThanOrEqual(2)
    expect(screen.getByLabelText('Tổng doanh thu theo loại')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(await screen.findByText('Dịch vụ báo cáo tạm gián đoạn.')).toBeInTheDocument()
    expect(screen.queryByLabelText('Tổng doanh thu theo loại')).not.toBeInTheDocument()
    expect(screen.queryByText('Gym 1 tháng')).not.toBeInTheDocument()
    expect(pkgSpy).toHaveBeenCalledTimes(3)
  })
})
