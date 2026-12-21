import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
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
import type { Shift, ShiftList, StaffMember } from '../types/hr'
import { ShiftsPage } from './ShiftsPage'

// 08:00 thứ Hai 07/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-07T01:00:00Z')

function shift(overrides: Partial<Shift> = {}): Shift {
  return {
    id: 51,
    staffId: 4,
    staffCode: 'NV004',
    staffName: 'Trần Thị Bình',
    role: 'RECEPTIONIST',
    date: '2026-12-10',
    startTime: '06:00',
    endTime: '14:00',
    startAt: '2026-12-09T23:00:00Z',
    endAt: '2026-12-10T07:00:00Z',
    attendance: { status: 'NOT_STARTED', checkInAt: null, checkOutAt: null },
    started: false,
    ...overrides,
  }
}

const past = shift({
  id: 50,
  date: '2026-12-07',
  startAt: '2026-12-06T23:00:00Z',
  endAt: '2026-12-07T07:00:00Z',
  attendance: { status: 'ON_TIME', checkInAt: null, checkOutAt: null },
  started: true,
})

const binh: StaffMember = {
  id: 4,
  staffCode: 'NV004',
  fullName: 'Trần Thị Bình',
  role: 'RECEPTIONIST',
  phone: '0901234567',
  baseSalary: 5_000_000,
  commissionPercent: null,
  canEditSalary: true,
}

const list = (shifts: Shift[]): ShiftList => ({
  branch: { id: 1, name: 'Chi nhánh 1' },
  from: '2026-12-07',
  to: '2026-12-13',
  shifts,
})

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
      <MemoryRouter initialEntries={['/nhan-su/ca-lam']}>
        <nav>
          <Link to="/nhan-su/ca-lam">Ca làm</Link>
          <Link to="/khac">Trang khác</Link>
        </nav>
        <Routes>
          <Route path="/nhan-su/ca-lam" element={<ShiftsPage />} />
          <Route path="/khac" element={<p>Nội dung trang khác</p>} />
        </Routes>
      </MemoryRouter>
    </BranchContext.Provider>,
  )
  return Object.assign(userEvent.setup(), { rerenderBranch: (nextBranchId: number | null) =>
    view.rerender(
      <BranchContext.Provider value={makeBranchContext(nextBranchId)}>
        <MemoryRouter initialEntries={['/nhan-su/ca-lam']}>
          <nav>
            <Link to="/nhan-su/ca-lam">Ca làm</Link>
            <Link to="/khac">Trang khác</Link>
          </nav>
          <Routes>
            <Route path="/nhan-su/ca-lam" element={<ShiftsPage />} />
            <Route path="/khac" element={<p>Nội dung trang khác</p>} />
          </Routes>
        </MemoryRouter>
      </BranchContext.Provider>,
    ),
  })
}

async function leavePageAndReturn(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByRole('link', { name: 'Trang khác' }))
  expect(await screen.findByText('Nội dung trang khác')).toBeVisible()
  await user.click(screen.getByRole('link', { name: 'Ca làm' }))
}

const thursday = () => screen.findByRole('region', { name: /Thứ Năm/ })
const monday = () => screen.findByRole('region', { name: /Thứ Hai/ })
// Nút đang gửi có thêm biểu tượng trong tên, nên tìm theo phần cuối tên.
const button = (scope: HTMLElement, name: string) =>
  within(scope).getByRole('button', { name: new RegExp(`${name}$`) })

async function confirmDelete(user: ReturnType<typeof userEvent.setup>) {
  const day = await thursday()
  await user.click(within(day).getByRole('button', { name: 'Bỏ ca' }))
  await user.click(await screen.findByRole('button', { name: 'Xác nhận bỏ ca' }))
}

beforeEach(() => {
  // Mỗi ca kiểm thử là một phiên đăng nhập mới: khóa và thông báo của ca trước không theo sang.
  beginSession()
  vi.restoreAllMocks()
  vi.spyOn(classTime, 'useClassClock').mockReturnValue(NOW)
  vi.spyOn(classTime, 'classNow').mockReturnValue(NOW)
  vi.spyOn(hrApi, 'shifts').mockResolvedValue(list([past, shift()]))
  vi.spyOn(hrApi, 'staff').mockResolvedValue({
    branch: { id: 1, name: 'Chi nhánh 1' },
    staff: [binh],
  })
  vi.spyOn(dashboardApi, 'branches').mockResolvedValue([
    { id: 1, code: 'CN1', name: 'Chi nhánh 1', status: 'ACTIVE' },
    { id: 2, code: 'CN2', name: 'Chi nhánh 2', status: 'ACTIVE' },
  ])
})

describe('Ca làm của chi nhánh (F13, M-13a)', () => {
  it('TC-F13.1.1-10b: xem tuần hiện tại; nút theo ca đã bắt đầu hay chưa', async () => {
    renderPage()

    const future = await thursday()
    expect(within(future).getByText('Trần Thị Bình')).toBeVisible()
    expect(within(future).getByText('06:00–14:00')).toBeVisible()
    expect(button(future, 'Sửa')).toBeEnabled()
    expect(button(future, 'Bỏ ca')).toBeEnabled()
    expect(within(future).queryByRole('button', { name: 'Chấm công' })).not.toBeInTheDocument()

    const started = await monday()
    expect(button(started, 'Chấm công')).toBeEnabled()
    expect(within(started).queryByRole('button', { name: 'Bỏ ca' })).not.toBeInTheDocument()
    expect(hrApi.shifts).toHaveBeenCalledWith({
      from: '2026-12-07',
      to: '2026-12-13',
      staffId: undefined,
      branchId: undefined,
    })
  })

  it('TC-F13.1.1-09b: chủ chuỗi chọn chi nhánh và chỉ xem lịch ca', async () => {
    const user = renderPage('SUPER_ADMIN', 1)

    const future = await thursday()
    expect(within(future).queryByRole('button')).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Xếp ca' })).not.toBeInTheDocument()
    expect(hrApi.shifts).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 1 }))

    user.rerenderBranch(2)
    await waitFor(() =>
      expect(hrApi.shifts).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 2 })),
    )
    expect(hrApi.staff).toHaveBeenLastCalledWith(2)
  })

  it('TC-F13.1.2-03b: bỏ ca phải xác nhận; ca biến khỏi lịch và có câu báo nói rõ ca nào', async () => {
    vi.spyOn(hrApi, 'deleteShift').mockResolvedValue(undefined)
    const user = renderPage()
    await thursday()
    vi.mocked(hrApi.shifts).mockResolvedValue(list([past]))
    await confirmDelete(user)

    expect(hrApi.deleteShift).toHaveBeenCalledWith(51)
    expect(await screen.findByText('Đã bỏ ca.')).toBeVisible()
    expect(screen.getByText('Lượt bỏ ca Trần Thị Bình · 10/12/2026 06:00–14:00')).toBeVisible()
    expect(within(await thursday()).getByText('Không có ca')).toBeVisible()
  })

  it('TC-F13.1.2-04b: ca vừa tới giờ lúc bấm xác nhận thì không gửi yêu cầu bỏ ca', async () => {
    const remove = vi.spyOn(hrApi, 'deleteShift').mockResolvedValue(undefined)
    const user = renderPage()
    const day = await thursday()
    await user.click(within(day).getByRole('button', { name: 'Bỏ ca' }))
    vi.mocked(classTime.classNow).mockReturnValue(new Date('2026-12-09T23:00:00Z'))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận bỏ ca' }))

    expect(remove).not.toHaveBeenCalled()
    expect(await screen.findByText('Ca đã bắt đầu, không sửa hoặc bỏ được.')).toBeVisible()
  })

  it('đang bỏ ca mà rời trang rồi quay lại: ca vẫn khóa, không gửi lần hai, có kết quả', async () => {
    const pending = deferred<void>()
    const remove = vi.spyOn(hrApi, 'deleteShift').mockReturnValue(pending.promise)
    const user = renderPage()
    await confirmDelete(user)
    await leavePageAndReturn(user)

    const day = await thursday()
    expect(button(day, 'Bỏ ca')).toHaveClass('ant-btn-loading')
    expect(button(day, 'Sửa')).toBeDisabled()
    await act(async () => pending.reject(problem(422, 'Ca đã bắt đầu, không sửa hoặc bỏ được.')))

    expect(remove).toHaveBeenCalledTimes(1)
    expect(await screen.findByText('Ca đã bắt đầu, không sửa hoặc bỏ được.')).toBeVisible()
  })

  it('TC-F13.1.2-02b: server từ chối thì form còn nguyên và hiện đúng câu của server', async () => {
    const detail = 'Nhân viên đã có ca từ 12:00 đến 18:00 ngày 10/12/2026.'
    const update = vi.spyOn(hrApi, 'updateShift').mockRejectedValue(problem(422, detail))
    const user = renderPage()
    await user.click(button(await thursday(), 'Sửa'))
    const dialog = await screen.findByRole('dialog', { name: 'Sửa ca' })
    fireEvent.change(within(dialog).getByLabelText('Giờ kết thúc'), { target: { value: '13:00' } })
    await user.click(within(dialog).getByRole('button', { name: 'Lưu ca' }))

    expect(await within(dialog).findByText(detail)).toBeInTheDocument()
    expect(within(dialog).getByLabelText('Giờ kết thúc')).toHaveValue('13:00')
    expect(update).toHaveBeenCalledWith(51, {
      staffId: 4,
      date: '2026-12-10',
      startTime: '06:00',
      endTime: '13:00',
    })

    // Đóng form rồi mở lại: lỗi của lần gửi trước không dính vào form mới, câu báo trên trang vẫn còn.
    await user.click(within(dialog).getByRole('button', { name: 'Quay lại' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(screen.getByText(detail)).toBeVisible()
    await user.click(button(await thursday(), 'Sửa'))
    expect(
      within(await screen.findByRole('dialog', { name: 'Sửa ca' })).queryByText(detail),
    ).not.toBeInTheDocument()
  })

  it('TC-F13.2.1-02b: ghi vắng xong thì lịch tải lại và hiện trạng thái mới', async () => {
    const record = vi.spyOn(hrApi, 'recordAttendance').mockResolvedValue(past)
    const user = renderPage()
    await user.click(button(await monday(), 'Chấm công'))
    const dialog = await screen.findByRole('dialog', { name: 'Chấm công' })
    await user.click(within(dialog).getByRole('radio', { name: 'Vắng' }))
    vi.mocked(hrApi.shifts).mockResolvedValue(
      list([{ ...past, attendance: { ...past.attendance, status: 'ABSENT' } }]),
    )
    await user.click(within(dialog).getByRole('button', { name: 'Lưu chấm công' }))

    expect(record).toHaveBeenCalledWith(50, {
      status: 'ABSENT',
      checkInTime: null,
      checkOutTime: null,
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(await within(await monday()).findByText('Vắng')).toBeVisible()
  })

  it('không tải được danh sách nhân viên thì lịch ca vẫn hiện, chỉ khóa nút Xếp ca', async () => {
    vi.mocked(hrApi.staff).mockRejectedValue(problem(500, 'Lỗi máy chủ.'))
    renderPage()

    expect(within(await thursday()).getByText('Trần Thị Bình')).toBeVisible()
    expect(await screen.findByText('Chưa tải được danh sách nhân viên.')).toBeVisible()
    expect(screen.getByRole('button', { name: 'Xếp ca' })).toBeDisabled()
  })

  it('TC-F13.4.1-04c: sửa lương lễ tân không gửi tỷ lệ hoa hồng, bảng tải lại sau khi lưu', async () => {
    const update = vi.spyOn(hrApi, 'updateSalary').mockResolvedValue(binh)
    const user = renderPage()
    await user.click(screen.getByRole('tab', { name: 'Nhân viên' }))
    await user.click(await screen.findByRole('button', { name: 'Sửa lương' }))
    const dialog = await screen.findByRole('dialog', { name: 'Sửa lương · Trần Thị Bình' })
    expect(within(dialog).queryByLabelText('Tỷ lệ hoa hồng (%)')).not.toBeInTheDocument()
    await user.clear(within(dialog).getByLabelText('Lương cứng (đ)'))
    await user.type(within(dialog).getByLabelText('Lương cứng (đ)'), '5500000')
    vi.mocked(hrApi.staff).mockResolvedValue({
      branch: { id: 1, name: 'Chi nhánh 1' },
      staff: [{ ...binh, baseSalary: 5_500_000 }],
    })
    await user.click(within(dialog).getByRole('button', { name: 'Lưu lương' }))

    expect(update).toHaveBeenCalledWith(4, { baseSalary: 5_500_000, commissionPercent: null })
    expect(await screen.findByText('5.500.000 đ')).toBeVisible()
    expect(screen.getByText('Lượt sửa lương Trần Thị Bình')).toBeVisible()
  })
})
