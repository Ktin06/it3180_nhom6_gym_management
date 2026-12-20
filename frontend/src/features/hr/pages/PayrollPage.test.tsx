import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../../auth/session-store'
import * as auth from '../../../auth/useAuth'
import { BranchContext } from '../../../hooks/useSelectedBranch'
import * as classTime from '../../classes/class-time'
import { dashboardApi } from '../../dashboard/api/dashboard'
import { hrApi } from '../api/hr-api'
import type { PayrollRow, PayrollSheet, PayrollStatus } from '../types/hr'
import { PayrollPage } from './PayrollPage'

// 08:00 thứ Hai 07/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-07T01:00:00Z')

function row(status: PayrollStatus, overrides: Partial<PayrollRow> = {}): PayrollRow {
  return {
    payrollId: 31,
    staffId: 4,
    staffCode: 'NV004',
    fullName: 'Trần Văn An',
    role: 'TRAINER',
    scheduledShifts: 24,
    absentShifts: 2,
    lateShifts: 1,
    earlyLeaveShifts: 0,
    ptSessionsDone: 10,
    baseAmount: 6_000_000,
    commissionAmount: 300_000,
    deduction: 500_000,
    total: 5_800_000,
    status,
    ...overrides,
  }
}

function sheet(
  status: PayrollStatus | null,
  rows: PayrollRow[] = status ? [row(status)] : [],
): PayrollSheet {
  return {
    branch: { id: 1, name: 'Chi nhánh 1' },
    month: '2026-11',
    status,
    rows,
    totals: {
      baseAmount: 6_000_000,
      commissionAmount: 300_000,
      deduction: 500_000,
      total: 5_800_000,
    },
  }
}

function problem(status: number, detail: string) {
  const error = new AxiosError('Request failed')
  error.response = {
    status,
    data: { status, detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return error
}

/** Lời gọi API bị giữ ở trạng thái chờ cho tới khi ca kiểm thử cho trả về. */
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

function renderPage(role: 'BRANCH_MANAGER' | 'SUPER_ADMIN' = 'BRANCH_MANAGER', branchId: number | null = 1) {
  vi.spyOn(auth, 'useAuth').mockReturnValue({
    user: { email: 'ql@gym.vn', role },
  } as ReturnType<typeof auth.useAuth>)
  const view = render(
    <BranchContext.Provider value={makeBranchContext(branchId)}>
      <MemoryRouter initialEntries={['/nhan-su/luong']}>
        <nav>
          <Link to="/nhan-su/luong">Bảng lương</Link>
          <Link to="/khac">Trang khác</Link>
        </nav>
        <Routes>
          <Route path="/nhan-su/luong" element={<PayrollPage />} />
          <Route path="/khac" element={<p>Nội dung trang khác</p>} />
        </Routes>
      </MemoryRouter>
    </BranchContext.Provider>,
  )
  return Object.assign(userEvent.setup(), { rerenderBranch: (nextBranchId: number | null) =>
    view.rerender(
      <BranchContext.Provider value={makeBranchContext(nextBranchId)}>
        <MemoryRouter initialEntries={['/nhan-su/luong']}>
          <nav>
            <Link to="/nhan-su/luong">Bảng lương</Link>
            <Link to="/khac">Trang khác</Link>
          </nav>
          <Routes>
            <Route path="/nhan-su/luong" element={<PayrollPage />} />
            <Route path="/khac" element={<p>Nội dung trang khác</p>} />
          </Routes>
        </MemoryRouter>
      </BranchContext.Provider>,
    ),
  })
}

type User = ReturnType<typeof userEvent.setup>

// Nút đang gửi có thêm biểu tượng trong tên, nên tìm theo phần cuối tên.
const named = (name: string) => ({ name: new RegExp(`${name}$`) })
const button = (name: string) => screen.getByRole('button', named(name))
const noButton = (name: string) =>
  expect(screen.queryByRole('button', named(name))).not.toBeInTheDocument()

async function pickMonth(user: User, label: string) {
  await user.click(screen.getByRole('combobox', { name: 'Tháng' }))
  await user.click(await screen.findByTitle(label))
}

async function confirmPayroll(user: User) {
  await user.click(button('Chốt bảng lương'))
  await user.click(await screen.findByRole('button', { name: 'Xác nhận chốt' }))
}

beforeEach(() => {
  // Mỗi ca kiểm thử là một phiên đăng nhập mới: khóa và thông báo của ca trước không theo sang.
  beginSession()
  vi.restoreAllMocks()
  vi.spyOn(classTime, 'classNow').mockReturnValue(NOW)
  vi.spyOn(hrApi, 'payroll').mockResolvedValue(sheet('DRAFT'))
  vi.spyOn(dashboardApi, 'branches').mockResolvedValue([
    { id: 1, code: 'CN1', name: 'Chi nhánh 1', status: 'ACTIVE' },
    { id: 2, code: 'CN2', name: 'Chi nhánh 2', status: 'ACTIVE' },
  ])
})

describe('Bảng lương tháng của chi nhánh (F13, M-13b)', () => {
  it('TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa tính chỉ có Tính lương, tính xong mới chốt được', async () => {
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet(null))
    const calculate = vi.spyOn(hrApi, 'calculatePayroll').mockResolvedValue(sheet('DRAFT'))
    const user = renderPage()

    expect(await screen.findByText('Chưa tính lương tháng 11/2026.')).toBeVisible()
    expect(hrApi.payroll).toHaveBeenCalledWith({ month: '2026-11', branchId: undefined })
    noButton('Chốt bảng lương')
    noButton('Đánh dấu đã trả')

    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('DRAFT'))
    await user.click(button('Tính lương'))

    expect(calculate).toHaveBeenCalledWith('2026-11')
    expect(await screen.findByText('Trần Văn An')).toBeVisible()
    expect(screen.getByText('Lượt tính lương tháng 11/2026')).toBeVisible()
    expect(screen.getByText('Đã tính lương.')).toBeVisible()
    expect(button('Chốt bảng lương')).toBeEnabled()
    noButton('Đánh dấu đã trả')
  })

  it('TC-F13.5.1-07b: tính lại bản nháp thì bảng hiện số mới, vẫn một dòng mỗi người', async () => {
    const calculate = vi.spyOn(hrApi, 'calculatePayroll').mockResolvedValue(sheet('DRAFT'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    const anRow = () => within(screen.getByRole('row', { name: /Trần Văn An/ }))
    expect(anRow().getByRole('cell', { name: '5.800.000 đ' })).toBeVisible()

    vi.mocked(hrApi.payroll).mockResolvedValue(
      sheet('DRAFT', [row('DRAFT', { deduction: 750_000, total: 5_550_000 })]),
    )
    await user.click(button('Tính lương'))

    expect(calculate).toHaveBeenCalledWith('2026-11')
    await waitFor(() => expect(anRow().getByRole('cell', { name: '5.550.000 đ' })).toBeVisible())
    expect(screen.getAllByText('Trần Văn An')).toHaveLength(1)
  })

  it('TC-F13.5.1-08b: bảng đã chốt vẫn tính lại được và nói rõ số đã chốt giữ nguyên', async () => {
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('CONFIRMED'))
    renderPage()
    await screen.findByText('Trần Văn An')

    expect(button('Tính lương')).toBeEnabled()
    noButton('Chốt bảng lương')
    expect(screen.getByText('Tính lương lần nữa không đổi số của các dòng đã chốt.')).toBeVisible()
  })

  it('TC-F13.5.2-01b: chốt phải xác nhận; chốt xong chỉ còn đánh dấu đã trả và tính lại', async () => {
    const confirm = vi.spyOn(hrApi, 'confirmPayroll').mockResolvedValue(sheet('CONFIRMED'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')

    await user.click(button('Chốt bảng lương'))
    expect(await screen.findByText('Chốt bảng lương tháng 11/2026?')).toBeInTheDocument()
    expect(confirm).not.toHaveBeenCalled()
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('CONFIRMED'))
    await user.click(screen.getByRole('button', { name: 'Xác nhận chốt' }))

    expect(confirm).toHaveBeenCalledWith('2026-11')
    expect(await screen.findByText('Đã chốt bảng lương.')).toBeVisible()
    expect(await screen.findByText('Đã chốt')).toBeVisible()
    noButton('Chốt bảng lương')
    expect(button('Đánh dấu đã trả')).toBeEnabled()
    expect(button('Tính lương')).toBeEnabled()
  })

  it('TC-F13.5.2-03b: còn buổi PT chưa xác nhận thì hiện đúng câu của server, bảng vẫn là nháp', async () => {
    const detail =
      'Còn 2 buổi PT trong tháng 11/2026 chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương.'
    vi.spyOn(hrApi, 'confirmPayroll').mockRejectedValue(problem(422, detail))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    await confirmPayroll(user)

    expect(await screen.findByText(detail)).toBeVisible()
    expect(screen.getByText('Lượt chốt bảng lương tháng 11/2026')).toBeVisible()
    expect(screen.getByText('Nháp')).toBeVisible()
    await waitFor(() => expect(button('Chốt bảng lương')).toBeEnabled())
  })

  it('TC-F13.5.2-05b: đánh dấu đã trả bảng đã chốt', async () => {
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('CONFIRMED'))
    const markPaid = vi.spyOn(hrApi, 'markPayrollPaid').mockResolvedValue(sheet('PAID'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')

    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('PAID'))
    await user.click(button('Đánh dấu đã trả'))

    expect(markPaid).toHaveBeenCalledWith('2026-11', [31])
    expect(await screen.findByText('Đã trả')).toBeVisible()
    noButton('Đánh dấu đã trả')
    noButton('Chốt bảng lương')
  })

  it('TC-F13.5.2-05c: bảng vừa có dòng nháp vừa có dòng đã chốt thì có cả chốt lẫn đánh dấu đã trả', async () => {
    // Nhân viên mới được tính sau khi cả bảng đã chốt.
    vi.mocked(hrApi.payroll).mockResolvedValue(
      sheet('DRAFT', [
        row('CONFIRMED'),
        row('DRAFT', { payrollId: 32, staffId: 9, fullName: 'Phạm Văn Mới' }),
      ]),
    )
    renderPage()
    await screen.findByText('Phạm Văn Mới')

    expect(button('Chốt bảng lương')).toBeEnabled()
    expect(button('Đánh dấu đã trả')).toBeEnabled()
  })

  it('TC-F13.5.2-08d: chủ chuỗi chọn chi nhánh, xem cùng bảng lương và không có nút nào', async () => {
    const user = renderPage('SUPER_ADMIN', 1)
    await screen.findByText('Trần Văn An')

    expect(hrApi.payroll).toHaveBeenLastCalledWith({ month: '2026-11', branchId: 1 })
    noButton('Tính lương')
    noButton('Chốt bảng lương')
    noButton('Đánh dấu đã trả')

    await pickMonth(user, '10/2026')
    user.rerenderBranch(2)
    // Đổi chi nhánh giữ nguyên tháng đang xem.
    await waitFor(() =>
      expect(hrApi.payroll).toHaveBeenLastCalledWith({ month: '2026-10', branchId: 2 }),
    )
  })

  it('TC-F13.5.1-09d: chỉ chọn được tháng đã kết thúc theo giờ Việt Nam', async () => {
    // 00:30 ngày 01/01/2027 giờ Việt Nam, còn là 31/12/2026 theo UTC.
    vi.mocked(classTime.classNow).mockReturnValue(new Date('2026-12-31T17:30:00Z'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')

    expect(hrApi.payroll).toHaveBeenCalledWith({ month: '2026-12', branchId: undefined })
    await user.click(screen.getByRole('combobox', { name: 'Tháng' }))
    expect(await screen.findByTitle('11/2026')).toBeInTheDocument()
    expect(screen.queryByTitle('01/2027')).not.toBeInTheDocument()
  })

  it('đang tính mà rời trang rồi quay lại: nút vẫn khóa, không gửi lần hai, có kết quả', async () => {
    const pending = deferred<PayrollSheet>()
    const calculate = vi.spyOn(hrApi, 'calculatePayroll').mockReturnValue(pending.promise)
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    await user.click(button('Tính lương'))
    await user.click(screen.getByRole('link', { name: 'Trang khác' }))
    await user.click(screen.getByRole('link', { name: 'Bảng lương' }))
    await screen.findByText('Trần Văn An')

    expect(button('Tính lương')).toHaveClass('ant-btn-loading')
    expect(button('Chốt bảng lương')).toBeDisabled()
    await act(async () => pending.reject(problem(422, 'Chỉ tính lương cho tháng đã kết thúc.')))

    expect(calculate).toHaveBeenCalledTimes(1)
    expect(await screen.findByText('Chỉ tính lương cho tháng đã kết thúc.')).toBeVisible()
  })

  it('đang chốt mà đổi tháng: tháng khác không chốt được, kết quả nói rõ là của tháng nào', async () => {
    const pending = deferred<PayrollSheet>()
    vi.spyOn(hrApi, 'confirmPayroll').mockReturnValue(pending.promise)
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    await confirmPayroll(user)
    await pickMonth(user, '10/2026')
    await screen.findByText('Trần Văn An')

    expect(button('Chốt bảng lương')).toBeDisabled()
    expect(button('Chốt bảng lương')).not.toHaveClass('ant-btn-loading')
    expect(button('Tính lương')).toBeDisabled()
    await act(async () => pending.resolve(sheet('CONFIRMED')))

    expect(await screen.findByText('Lượt chốt bảng lương tháng 11/2026')).toBeVisible()
    await waitFor(() => expect(button('Chốt bảng lương')).toBeEnabled())
  })

  it('mở hộp xác nhận rồi đổi tháng thì hộp đóng, không chốt nhầm tháng', async () => {
    const confirm = vi.spyOn(hrApi, 'confirmPayroll')
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    await user.click(button('Chốt bảng lương'))
    await screen.findByRole('button', { name: 'Xác nhận chốt' })
    await pickMonth(user, '10/2026')
    await screen.findByText('Trần Văn An')

    expect(screen.queryByRole('button', { name: 'Xác nhận chốt' })).not.toBeInTheDocument()
    expect(confirm).not.toHaveBeenCalled()
  })

  it('chốt xong mà tải lại lỗi: bảng hiện kết quả máy chủ trả cùng lượt chốt', async () => {
    vi.spyOn(hrApi, 'confirmPayroll').mockResolvedValue(sheet('CONFIRMED'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    vi.mocked(hrApi.payroll).mockRejectedValue(problem(500, 'Máy chủ đang bận.'))
    await confirmPayroll(user)

    expect(await screen.findByRole('button', { name: 'Thử lại' })).toBeVisible()
    expect(screen.getByText('Đã chốt')).toBeVisible()
    expect(screen.queryByText('Nháp')).not.toBeInTheDocument()
    noButton('Chốt bảng lương')
    expect(button('Đánh dấu đã trả')).toBeEnabled()
  })

  it('mất phản hồi nhưng máy chủ đã chốt thì báo đã chốt, không bảo thử lại', async () => {
    vi.spyOn(hrApi, 'confirmPayroll').mockRejectedValue(new AxiosError('Network Error'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('CONFIRMED'))
    await confirmPayroll(user)

    expect(await screen.findByText('Đã chốt bảng lương.')).toBeVisible()
    expect(screen.queryByText(/Vui lòng thử lại/)).not.toBeInTheDocument()
    expect(screen.getByText('Đã chốt')).toBeVisible()
  })

  it('mất phản hồi và không đọc lại được thì nói chưa rõ kết quả, nút khóa', async () => {
    vi.mocked(hrApi.payroll).mockResolvedValue(sheet('CONFIRMED'))
    vi.spyOn(hrApi, 'markPayrollPaid').mockRejectedValue(new AxiosError('Network Error'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    vi.mocked(hrApi.payroll).mockRejectedValue(new AxiosError('Network Error'))
    await user.click(button('Đánh dấu đã trả'))

    expect(
      await screen.findByText('Mất kết nối nên chưa rõ kết quả. Tải lại bảng để kiểm tra.'),
    ).toBeVisible()
    expect(button('Đánh dấu đã trả')).toBeDisabled()
  })

  it('bàn phím: hộp xác nhận giữ tiêu điểm, Tab không sang được Đánh dấu đã trả', async () => {
    vi.mocked(hrApi.payroll).mockResolvedValue(
      sheet('DRAFT', [row('CONFIRMED'), row('DRAFT', { payrollId: 32, staffId: 9 })]),
    )
    const markPaid = vi.spyOn(hrApi, 'markPayrollPaid')
    const confirm = vi.spyOn(hrApi, 'confirmPayroll')
    const user = renderPage()
    await screen.findAllByText('Trần Văn An')

    const payButton = button('Đánh dấu đã trả')
    button('Chốt bảng lương').focus()
    await user.keyboard('{Enter}')
    const dialog = await screen.findByRole('dialog')
    await waitFor(() => expect(dialog).toContainElement(document.activeElement as HTMLElement))
    for (let step = 0; step < 6; step++) {
      await user.tab()
      expect(payButton).not.toHaveFocus()
    }
    expect(markPaid).not.toHaveBeenCalled()
    expect(confirm).not.toHaveBeenCalled()
  })

  it('chọn được tháng đã kết thúc của các năm trước', async () => {
    vi.mocked(classTime.classNow).mockReturnValue(new Date('2028-12-07T01:00:00Z'))
    const user = renderPage()
    await screen.findByText('Trần Văn An')
    await user.type(screen.getByRole('combobox', { name: 'Tháng' }), '11/2026')
    await user.click(await screen.findByTitle('11/2026'))

    await waitFor(() =>
      expect(hrApi.payroll).toHaveBeenLastCalledWith({ month: '2026-11', branchId: undefined }),
    )
  })
})
