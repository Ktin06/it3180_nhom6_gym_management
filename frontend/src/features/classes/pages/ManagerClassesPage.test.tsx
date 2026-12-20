import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../../auth/session-store'
import * as auth from '../../../auth/useAuth'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { http } from '../../../services/http'
import { branchesApi } from '../../branches/api/branches-api'
import type { Branch } from '../../branches/types/branch'
import { membersApi } from '../../members/api/members'
import { classApi } from '../class-api'
import * as classTime from '../class-time'
import { managerClassApi, type ClassSchedule, type ManagementSession } from '../manager-class-api'
import { ManagerClassesPage } from './ManagerClassesPage'

// 10:00 thứ Sáu 04/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-04T03:00:00Z')

function session(overrides: Partial<ManagementSession> = {}): ManagementSession {
  return {
    id: 30,
    branchId: 1,
    branchName: 'Chi nhánh 1',
    className: 'Yoga',
    roomName: 'Phòng A',
    trainerName: 'Lê Văn Huấn',
    startAt: '2026-12-05T11:00:00Z',
    endAt: '2026-12-05T12:00:00Z',
    status: 'SCHEDULED',
    capacity: 20,
    occupied: 0,
    ...overrides,
  }
}

const schedule: ClassSchedule = {
  id: 4,
  branchId: 1,
  classTypeId: 2,
  trainerId: 3,
  roomId: 1,
  dayOfWeek: 6,
  startTime: '18:00:00',
  endTime: '19:00:00',
  capacity: 15,
  validFrom: '2026-12-01',
  validTo: null,
  status: 'ACTIVE',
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

function renderPage(role: 'BRANCH_MANAGER' | 'SUPER_ADMIN' = 'BRANCH_MANAGER') {
  vi.spyOn(auth, 'useAuth').mockReturnValue({
    user: { email: 'ql@gym.vn', role },
  } as ReturnType<typeof auth.useAuth>)
  render(
    <MemoryRouter>
      {role === 'SUPER_ADMIN' ? (
        <BranchProvider>
          <BranchSwitcher />
          <ManagerClassesPage />
        </BranchProvider>
      ) : (
        <ManagerClassesPage />
      )}
    </MemoryRouter>,
  )
  return userEvent.setup()
}

/** Chủ chuỗi chọn chi nhánh trên thanh trên (M-18b), không còn ô chọn riêng trong M-04. */
async function chooseTopBranch(id: number | '') {
  const select = await screen.findByRole('combobox', { name: 'Chi nhánh đang xem' })
  await waitFor(() => expect(select).toBeEnabled())
  fireEvent.change(select, { target: { value: String(id) } })
}

function branch(id: number, status: Branch['status'] = 'ACTIVE'): Branch {
  return { id, code: `CN0${id}`, name: `Chi nhánh ${id}`, status } as Branch
}

/** Màn quản lý lớp cạnh một trang khác dưới cùng router, để thử ca rời trang rồi quay lại. */
function renderInApp() {
  vi.spyOn(auth, 'useAuth').mockReturnValue({
    user: { email: 'ql@gym.vn', role: 'BRANCH_MANAGER' },
  } as ReturnType<typeof auth.useAuth>)
  render(
    <MemoryRouter initialEntries={['/classes']}>
      <nav>
        <Link to="/classes">Quản lý lớp</Link>
        <Link to="/khac">Trang khác</Link>
      </nav>
      <Routes>
        <Route path="/classes" element={<ManagerClassesPage />} />
        <Route path="/khac" element={<p>Nội dung trang khác</p>} />
      </Routes>
    </MemoryRouter>,
  )
  return userEvent.setup()
}

async function leavePageAndReturn(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByRole('link', { name: 'Trang khác' }))
  expect(await screen.findByText('Nội dung trang khác')).toBeVisible()
  await user.click(screen.getByRole('link', { name: 'Quản lý lớp' }))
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

// Buổi A (id 30) vào thứ Bảy 05/12, buổi B (id 31) vào Chủ nhật 06/12: mỗi buổi một khối ngày riêng.
const sessionB = session({
  id: 31,
  startAt: '2026-12-06T11:00:00Z',
  endAt: '2026-12-06T12:00:00Z',
})
const dayA = () => screen.findByRole('region', { name: /5 tháng 12/ })
const dayB = () => screen.findByRole('region', { name: /6 tháng 12/ })
// Nút đang gửi có thêm biểu tượng trong tên, nên tìm theo phần cuối tên.
const button = (within_: HTMLElement, name: string) =>
  within(within_).getByRole('button', { name: new RegExp(`${name}$`) })

async function typeCapacity(user: ReturnType<typeof userEvent.setup>, value: string) {
  const input = screen.getByLabelText('Sức chứa mới')
  await user.clear(input)
  await user.type(input, value)
  return input
}

function page(content: ClassSchedule[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: 1 }
}

async function openSchedules(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByRole('tab', { name: 'Lịch lặp' }))
  const card = await screen.findByRole('article', { name: 'Yoga · Thứ 7' })
  await waitFor(() => expect(button(card, 'Sửa')).toBeEnabled())
  return card
}

beforeEach(() => {
  // Mỗi ca là một phiên đăng nhập mới: khóa và thông báo của ca trước không theo sang.
  beginSession()
  vi.spyOn(classTime, 'useClassClock').mockReturnValue(NOW)
  vi.spyOn(classTime, 'classNow').mockReturnValue(NOW)
  vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([session()])
  vi.spyOn(branchesApi, 'list').mockResolvedValue([branch(1)])
  vi.spyOn(managerClassApi, 'rooms').mockResolvedValue([
    { id: 1, branchId: 1, name: 'Phòng A', capacity: 20, status: 'ACTIVE' },
    { id: 2, branchId: 1, name: 'Phòng B', capacity: 25, status: 'ACTIVE' },
  ])
  vi.spyOn(managerClassApi, 'trainers').mockResolvedValue([
    { id: 3, branchId: 1, fullName: 'Lê Văn Huấn' },
  ])
  vi.spyOn(managerClassApi, 'classTypes').mockResolvedValue([
    { id: 2, name: 'Yoga', status: 'ACTIVE' },
  ])
  vi.spyOn(managerClassApi, 'schedules').mockResolvedValue({
    content: [schedule],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
  })
})
afterEach(() => vi.restoreAllMocks())

describe('quản lý lớp học M-04', () => {
  it('TC-F8.7.1-10c: đổi giờ gửi giờ Việt Nam và tải lại lịch', async () => {
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const start = within(form).getByLabelText('Bắt đầu')
    await user.clear(start)
    await user.type(start, '17:30')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        30,
        '2026-12-05T17:30:00+07:00',
        '2026-12-05T12:00:00Z',
      ),
    )
    expect(await screen.findByText('Đã đổi giờ buổi học, chỗ đã đặt được giữ.')).toBeVisible()
    expect(managerClassApi.sessions).toHaveBeenCalledTimes(2)
  })

  it('TC-F8.7.1-07b: sức chứa bị từ chối thì hiện nguyên câu của API', async () => {
    vi.spyOn(managerClassApi, 'changeCapacity').mockRejectedValue(
      problem(422, 'Sức chứa vượt sức chứa phòng (20 chỗ).'),
    )
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '30')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

    expect(await screen.findByText('Sức chứa vượt sức chứa phòng (20 chỗ).')).toBeVisible()
  })

  it('TC-F8.7.1-11b: hủy buổi phải xác nhận trước khi gửi', async () => {
    const cancel = vi.spyOn(managerClassApi, 'cancelSession').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    expect(cancel).not.toHaveBeenCalled()
    const confirm = await screen.findByRole('tooltip')
    await user.click(within(confirm).getByRole('button', { name: 'Hủy buổi' }))

    await waitFor(() => expect(cancel).toHaveBeenCalledWith(30))
  })

  it('TC-F8.6.1-06b: buổi đã qua ngày có liên kết sửa điểm danh, không có nút đổi buổi', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ id: 21, startAt: '2026-12-03T11:00:00Z', endAt: '2026-12-03T12:00:00Z' }),
    ])
    renderPage()

    expect(await screen.findByRole('link', { name: 'Sửa điểm danh' })).toHaveAttribute(
      'href',
      '/classes/21/diem-danh',
    )
    expect(screen.queryByRole('button', { name: 'Đổi giờ' })).not.toBeInTheDocument()
  })

  it('TC-F8.6.1-06c: buổi COMPLETED đã qua ngày vẫn mở được màn sửa điểm danh', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({
        id: 22,
        status: 'COMPLETED',
        startAt: '2026-12-03T11:00:00Z',
        endAt: '2026-12-03T12:00:00Z',
      }),
    ])
    renderPage()

    expect(await screen.findByRole('link', { name: 'Sửa điểm danh' })).toHaveAttribute(
      'href',
      '/classes/22/diem-danh',
    )
    expect(screen.getByText('Đã hoàn thành')).toBeVisible()
  })

  it('TC-F8.6.1-06g: M-04 tải buổi học từ API quản lý có đăng nhập, không dùng lịch công khai', async () => {
    vi.mocked(managerClassApi.sessions).mockRestore()
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: [session()] })
    const publicCalendar = vi.spyOn(classApi, 'publicCalendar')
    renderPage()

    expect(await screen.findByRole('button', { name: 'Đổi giờ' })).toBeVisible()
    // Không kèm publicRequest: yêu cầu mang access token và được làm mới phiên khi gặp 401.
    expect(get.mock.calls).toEqual([
      ['/class-sessions', { params: { from: '2026-11-27', to: '2026-12-18' } }],
    ])
    expect(publicCalendar).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-08d: chủ chuỗi chỉ có phần buổi học, không có lịch lặp hay gỡ khóa', async () => {
    renderPage('SUPER_ADMIN')
    await chooseTopBranch(1)

    expect(await screen.findByRole('button', { name: 'Đổi phòng' })).toBeVisible()
    expect(managerClassApi.rooms).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('tab')).not.toBeInTheDocument()
    expect(managerClassApi.schedules).not.toHaveBeenCalled()
  })

  it('TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi nhánh trên thanh chung, Toàn chuỗi thì nhắc chọn chi nhánh', async () => {
    vi.spyOn(branchesApi, 'list').mockResolvedValue([branch(1), branch(2, 'INACTIVE')])
    vi.spyOn(managerClassApi, 'sessions').mockImplementation(async (filter) =>
      filter.branchId === 2 ? [session({ branchId: 2, branchName: 'Chi nhánh 2' })] : [],
    )
    renderPage('SUPER_ADMIN')

    expect(
      await screen.findByText('Chọn một chi nhánh trên thanh trên để xem trang này.'),
    ).toBeVisible()
    expect(managerClassApi.sessions).not.toHaveBeenCalled()
    expect(screen.queryByRole('combobox', { name: 'Chi nhánh' })).not.toBeInTheDocument()

    // Chi nhánh đã ngừng vẫn chọn được để hủy các buổi còn người đặt (AC-F8.7.1-08).
    await chooseTopBranch(2)
    expect(await screen.findByRole('button', { name: 'Hủy buổi' })).toBeVisible()
    expect(managerClassApi.sessions).toHaveBeenCalledWith(expect.objectContaining({ branchId: 2 }))
    expect(managerClassApi.rooms).toHaveBeenCalledWith(2)

    await chooseTopBranch('')
    expect(
      await screen.findByText('Chọn một chi nhánh trên thanh trên để xem trang này.'),
    ).toBeVisible()
    expect(screen.queryByRole('button', { name: 'Hủy buổi' })).not.toBeInTheDocument()
  })

  it('TC-F8.7.1-05d: sửa lịch lặp giữ loại lớp cũ và báo buổi đã sinh giữ nguyên', async () => {
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('tab', { name: 'Lịch lặp' }))
    const card = await screen.findByRole('article', { name: 'Yoga · Thứ 7' })
    await user.click(within(card).getByRole('button', { name: /Sửa/ }))
    const capacity = screen.getByLabelText('Sức chứa')
    await user.clear(capacity)
    await user.type(capacity, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    await waitFor(() =>
      expect(update).toHaveBeenCalledWith(4, {
        classTypeId: 2,
        trainerId: 3,
        roomId: 1,
        dayOfWeek: 6,
        startTime: '18:00:00',
        endTime: '19:00:00',
        capacity: 18,
        validFrom: '2026-12-01',
        validTo: null,
      }),
    )
    expect(await screen.findByText('Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.')).toBeVisible()
  })

  it('TC-F8.7.1-02b: thiếu dữ liệu thì không gửi yêu cầu tạo lịch', async () => {
    const create = vi.spyOn(managerClassApi, 'createSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('tab', { name: 'Lịch lặp' }))
    const open = await screen.findByRole('button', { name: 'Tạo lịch lặp' })
    await waitFor(() => expect(open).toBeEnabled())
    await user.click(open)
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    expect(await screen.findByText(/Vui lòng điền đủ loại lớp/)).toBeVisible()
    expect(create).not.toHaveBeenCalled()
  })

  it('TC-F8.6.1-10b: tìm hội viên rồi xác nhận mới gỡ khóa đặt lớp', async () => {
    vi.spyOn(membersApi, 'list').mockResolvedValue({
      content: [
        {
          id: 7,
          memberCode: 'HV000007',
          fullName: 'Trần Thị Mai',
          phone: '0900000007',
          email: null,
          status: 'ACTIVE',
          homeBranchId: 1,
          hasAvatar: false,
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    })
    const unlock = vi.spyOn(managerClassApi, 'unlockBooking').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('tab', { name: 'Gỡ khóa đặt lớp' }))
    await user.type(screen.getByRole('searchbox', { name: 'Tìm hội viên' }), 'Mai{Enter}')
    await user.click(await screen.findByRole('button', { name: 'Gỡ khóa đặt lớp' }))
    const confirm = await screen.findByRole('tooltip')
    await user.click(within(confirm).getByRole('button', { name: 'Gỡ khóa' }))

    await waitFor(() => expect(unlock).toHaveBeenCalledWith(7))
  })

  it('TC-F8.7.1-07c: đổi khoảng ngày khi đang chờ lưu thì tải lại theo khoảng ngày mới', async () => {
    let finish = () => {}
    vi.spyOn(managerClassApi, 'changeCapacity').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    const from = screen.getByLabelText('Từ ngày')
    await user.clear(from)
    await user.type(from, '2026-12-01')
    await user.click(screen.getByRole('button', { name: 'Xem lịch' }))
    await act(async () => finish())

    await waitFor(() => expect(managerClassApi.sessions).toHaveBeenCalledTimes(3))
    expect(managerClassApi.sessions).toHaveBeenLastCalledWith(
      expect.objectContaining({ from: '2026-12-01' }),
    )
  })

  it('TC-F8.7.1-10d: mở form đổi buổi khác khi đang chờ lưu thì lưu xong vẫn giữ form và giờ vừa nhập', async () => {
    const calendar = vi
      .spyOn(managerClassApi, 'sessions')
      .mockResolvedValue([
        session(),
        session({ id: 31, startAt: '2026-12-06T11:00:00Z', endAt: '2026-12-06T12:00:00Z' }),
      ])
    let finish = () => {}
    vi.spyOn(managerClassApi, 'changeCapacity').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    const user = renderPage()

    await user.click((await screen.findAllByRole('button', { name: 'Sửa sức chứa' }))[0])
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await user.click(screen.getByRole('button', { name: 'Đổi giờ' }))
    const start = within(screen.getByRole('form', { name: 'Đổi giờ' })).getByLabelText('Bắt đầu')
    await user.clear(start)
    await user.type(start, '17:30')
    await act(async () => finish())

    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    await waitFor(() => expect(calendar).toHaveBeenCalledTimes(2))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    expect(within(form).getByLabelText('Bắt đầu')).toHaveValue('17:30')
  })

  it('TC-F8.7.1-05e: mở sửa lịch lặp khác khi đang chờ lưu thì lưu xong không đóng form vừa mở', async () => {
    vi.spyOn(managerClassApi, 'schedules').mockResolvedValue({
      content: [schedule, { ...schedule, id: 5, dayOfWeek: 2, capacity: 12 }],
      page: 0,
      size: 20,
      totalElements: 2,
      totalPages: 1,
    })
    let finish = () => {}
    vi.spyOn(managerClassApi, 'updateSchedule').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    const user = renderPage()

    await user.click(await screen.findByRole('tab', { name: 'Lịch lặp' }))
    const [first, second] = await screen.findAllByRole('article')
    await waitFor(() => expect(within(first).getByRole('button', { name: /Sửa/ })).toBeEnabled())
    await user.click(within(first).getByRole('button', { name: /Sửa/ }))
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))
    await user.click(within(second).getByRole('button', { name: /Sửa/ }))
    await act(async () => finish())

    expect(await screen.findByText('Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.')).toBeVisible()
    expect(screen.getByLabelText('Sức chứa')).toHaveValue(12)
  })

  it('TC-F8.7.1-10e: tải lại lịch lỗi (503) rồi bấm Thử lại thì form đổi giờ đang mở của buổi khác vẫn giữ giờ vừa nhập', async () => {
    const saving = deferred<void>()
    const calendar = vi
      .spyOn(managerClassApi, 'sessions')
      .mockResolvedValueOnce([session(), sessionB])
      .mockRejectedValueOnce(problem(503, 'Hệ thống đang bận, vui lòng thử lại.'))
      .mockResolvedValue([session(), sessionB])
    vi.spyOn(managerClassApi, 'changeCapacity').mockReturnValue(saving.promise)
    const user = renderPage()

    await user.click(button(await dayA(), 'Sửa sức chứa'))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await user.click(button(await dayB(), 'Đổi giờ'))
    const start = () =>
      within(screen.getByRole('form', { name: 'Đổi giờ' })).getByLabelText('Bắt đầu')
    await user.clear(start())
    await user.type(start(), '17:30')
    await act(async () => saving.resolve())

    expect(await screen.findByText('Hệ thống đang bận, vui lòng thử lại.')).toBeVisible()
    expect(screen.getByText('Đã sửa sức chứa.')).toBeVisible()
    expect(start()).toHaveValue('17:30')

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))

    await waitFor(() => expect(calendar).toHaveBeenCalledTimes(3))
    await waitFor(() =>
      expect(screen.queryByText('Hệ thống đang bận, vui lòng thử lại.')).not.toBeInTheDocument(),
    )
    expect(start()).toHaveValue('17:30')
  })

  it('TC-F8.7.1-11c: hủy buổi xong mà lịch mới chưa về thì buổi đã hiện Đã hủy và không còn nút sửa hay hủy', async () => {
    const reload = deferred<ManagementSession[]>()
    vi.spyOn(managerClassApi, 'sessions')
      .mockResolvedValueOnce([session()])
      .mockReturnValueOnce(reload.promise)
    const cancel = vi.spyOn(managerClassApi, 'cancelSession').mockResolvedValue()
    const changeCapacity = vi.spyOn(managerClassApi, 'changeCapacity').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    const confirm = await screen.findByRole('tooltip')
    // Hộp thoại nằm ngay trong khối của buổi, nên khối dịch chuyển thì hộp thoại đi theo.
    expect(await dayA()).toContainElement(confirm)
    await user.click(within(confirm).getByRole('button', { name: 'Hủy buổi' }))

    expect(await screen.findByText('Đã hủy buổi học.')).toBeVisible()
    const day = await dayA()
    expect(within(day).getByText('Đã hủy')).toBeVisible()
    for (const name of ['Đổi giờ', 'Đổi phòng', 'Sửa sức chứa', 'Hủy buổi'])
      expect(within(day).queryByRole('button', { name })).not.toBeInTheDocument()
    expect(managerClassApi.sessions).toHaveBeenCalledTimes(2)

    await act(async () => reload.resolve([session({ status: 'CANCELLED' })]))
    expect(within(await dayA()).getByText('Đã hủy')).toBeVisible()
    expect(cancel).toHaveBeenCalledTimes(1)
    expect(changeCapacity).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-10f: buổi qua nửa đêm (23:30 đến 00:30 hôm sau) đổi giờ bắt đầu thành 23:45 thì gửi được, ngày kết thúc vẫn là hôm sau', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ startAt: '2026-12-05T16:30:00Z', endAt: '2026-12-05T17:30:00Z' }),
    ])
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    expect(within(form).getByLabelText('Ngày mới')).toHaveValue('2026-12-05')
    expect(within(form).getByLabelText('Ngày kết thúc')).toHaveValue('2026-12-06')
    expect(within(form).getByLabelText('Kết thúc')).toHaveValue('00:30')
    const start = within(form).getByLabelText('Bắt đầu')
    await user.clear(start)
    await user.type(start, '23:45')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        30,
        '2026-12-05T23:45:00+07:00',
        '2026-12-05T17:30:00Z',
      ),
    )
    expect(screen.queryByText(/giờ kết thúc phải sau giờ bắt đầu/)).not.toBeInTheDocument()
  })

  it('TC-F8.7.1-10g: buổi có giờ lẻ giây, chỉ sửa giờ kết thúc thì giờ bắt đầu gửi lại đúng mốc API đã trả', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ startAt: '2026-12-05T11:00:30Z', endAt: '2026-12-05T12:00:45Z' }),
    ])
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const end = within(form).getByLabelText('Kết thúc')
    await user.clear(end)
    await user.type(end, '19:30')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        30,
        '2026-12-05T11:00:30Z',
        '2026-12-05T19:30:00+07:00',
      ),
    )
  })

  it('TC-F8.7.1-10h: chỉ đổi ngày của buổi qua nửa đêm thì ngày kết thúc đi theo và hai giờ giữ nguyên, kể cả giây', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ startAt: '2026-12-05T16:30:30Z', endAt: '2026-12-05T17:30:45Z' }),
    ])
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const date = within(form).getByLabelText('Ngày mới')
    await user.clear(date)
    await user.type(date, '2026-12-07')
    expect(within(form).getByLabelText('Ngày kết thúc')).toHaveValue('2026-12-08')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        30,
        '2026-12-07T23:30:30+07:00',
        '2026-12-08T00:30:45+07:00',
      ),
    )
  })

  it('TC-F8.7.1-10i: giờ kết thúc không sau giờ bắt đầu, hoặc ngày kết thúc trước ngày bắt đầu, thì báo lỗi và không gửi', async () => {
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const end = within(form).getByLabelText('Kết thúc')
    await user.clear(end)
    await user.type(end, '18:00')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))
    expect(
      await screen.findByText('Chọn ngày và giờ; giờ kết thúc phải sau giờ bắt đầu.'),
    ).toBeVisible()

    await user.clear(end)
    await user.type(end, '19:00')
    const endDate = within(form).getByLabelText('Ngày kết thúc')
    await user.clear(endDate)
    await user.type(endDate, '2026-12-04')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    expect(
      await screen.findByText('Chọn ngày và giờ; giờ kết thúc phải sau giờ bắt đầu.'),
    ).toBeVisible()
    expect(changeTime).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-10j: mở form đổi giờ trước giờ bắt đầu nhưng bấm lưu khi buổi đã bắt đầu thì không gửi, báo lý do và bỏ các nút của buổi', async () => {
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const end = within(form).getByLabelText('Kết thúc')
    await user.clear(end)
    await user.type(end, '19:30')
    vi.mocked(classTime.classNow).mockReturnValue(new Date('2026-12-05T11:00:01Z'))
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    expect(
      await screen.findByText('Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.'),
    ).toBeVisible()
    expect(changeTime).not.toHaveBeenCalled()
    await waitFor(() =>
      expect(screen.queryByRole('form', { name: 'Đổi giờ' })).not.toBeInTheDocument(),
    )
    expect(screen.queryByRole('button', { name: 'Đổi giờ' })).not.toBeInTheDocument()
  })

  it('TC-F8.7.1-11d: mở hộp thoại hủy trước giờ bắt đầu nhưng bấm xác nhận khi buổi đã bắt đầu thì không gửi và báo lý do', async () => {
    const cancel = vi.spyOn(managerClassApi, 'cancelSession').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    const confirm = await screen.findByRole('tooltip')
    vi.mocked(classTime.classNow).mockReturnValue(new Date('2026-12-05T11:00:00Z'))
    await user.click(within(confirm).getByRole('button', { name: 'Hủy buổi' }))

    expect(
      await screen.findByText('Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.'),
    ).toBeVisible()
    expect(cancel).not.toHaveBeenCalled()
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Sửa sức chứa' })).not.toBeInTheDocument(),
    )
  })

  it('TC-F8.7.1-07d: đang chờ lưu sức chứa thì ô nhập của form đó khóa, gõ thêm không đổi giá trị và chỉ một yêu cầu được gửi', async () => {
    const saving = deferred<void>()
    const changeCapacity = vi
      .spyOn(managerClassApi, 'changeCapacity')
      .mockReturnValue(saving.promise)
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    const input = await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() => expect(input).toBeDisabled())
    await user.type(input, '0')
    expect(input).toHaveValue(18)
    // Sự kiện nhập gửi thẳng tới ô đã khóa cũng không đổi nội dung đã gửi.
    fireEvent.change(input, { target: { value: '30' } })
    expect(input).toHaveValue(18)
    expect(screen.getByRole('button', { name: 'Đóng' })).toBeDisabled()

    await act(async () => saving.resolve())
    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    expect(changeCapacity).toHaveBeenCalledTimes(1)
    expect(changeCapacity).toHaveBeenCalledWith(30, 18)
  })

  it('TC-F8.7.1-07e: lưu sức chứa xong mà lịch mới chưa về thì các nút của buổi đó khóa, có lịch mới thì mở lại', async () => {
    const reload = deferred<ManagementSession[]>()
    vi.spyOn(managerClassApi, 'sessions')
      .mockResolvedValueOnce([session(), sessionB])
      .mockReturnValueOnce(reload.promise)
    vi.spyOn(managerClassApi, 'changeCapacity').mockResolvedValue()
    const user = renderPage()

    const day = await dayA()
    await user.click(button(day, 'Sửa sức chứa'))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    for (const name of ['Đổi giờ', 'Đổi phòng', 'Sửa sức chứa', 'Hủy buổi'])
      await waitFor(() => expect(button(day, name)).toBeDisabled())
    // Buổi khác không bị khóa theo.
    expect(button(await dayB(), 'Đổi giờ')).toBeEnabled()

    await act(async () => reload.resolve([session(), sessionB]))
    for (const name of ['Đổi giờ', 'Đổi phòng', 'Sửa sức chứa', 'Hủy buổi'])
      await waitFor(() => expect(button(day, name)).toBeEnabled())
  })

  it('TC-F8.7.1-07f: sức chứa bị từ chối mà lịch mới chưa về thì form còn nguyên số vừa nhập, nút lưu khóa tới khi có lịch mới', async () => {
    const reload = deferred<ManagementSession[]>()
    vi.spyOn(managerClassApi, 'sessions')
      .mockResolvedValueOnce([session()])
      .mockReturnValueOnce(reload.promise)
    const changeCapacity = vi
      .spyOn(managerClassApi, 'changeCapacity')
      .mockRejectedValue(problem(422, 'Sức chứa vượt sức chứa phòng (20 chỗ).'))
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '30')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

    expect(await screen.findByText('Sức chứa vượt sức chứa phòng (20 chỗ).')).toBeVisible()
    const form = screen.getByRole('form', { name: 'Sửa sức chứa' })
    expect(within(form).getByLabelText('Sức chứa mới')).toHaveValue(30)
    await waitFor(() => expect(button(form, 'Lưu thay đổi')).toBeDisabled())
    expect(within(form).getByLabelText('Sức chứa mới')).toBeEnabled()

    await act(async () => reload.resolve([session()]))
    await waitFor(() => expect(button(form, 'Lưu thay đổi')).toBeEnabled())
    expect(within(form).getByLabelText('Sức chứa mới')).toHaveValue(30)
    expect(changeCapacity).toHaveBeenCalledTimes(1)
  })

  it('TC-F8.7.1-07g: đang chờ lưu sức chứa mà rời trang rồi quay lại thì buổi vẫn khóa, chỉ một yêu cầu, lưu xong thì trang vừa mở báo kết quả và tải lại lịch', async () => {
    const saving = deferred<void>()
    const changeCapacity = vi
      .spyOn(managerClassApi, 'changeCapacity')
      .mockReturnValue(saving.promise)
    const cancel = vi.spyOn(managerClassApi, 'cancelSession').mockResolvedValue()
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([session(), sessionB])
    const user = renderInApp()

    await user.click(button(await dayA(), 'Sửa sức chứa'))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await leavePageAndReturn(user)

    const day = await dayA()
    for (const name of ['Đổi giờ', 'Đổi phòng', 'Hủy buổi'])
      expect(button(day, name)).toBeDisabled()
    await user.click(button(day, 'Sửa sức chứa'))
    expect(screen.queryByRole('form', { name: 'Sửa sức chứa' })).not.toBeInTheDocument()
    // Mỗi lúc một thao tác ghi: buổi khác cũng chưa hủy được.
    expect(button(await dayB(), 'Hủy buổi')).toBeDisabled()
    const calls = vi.mocked(managerClassApi.sessions).mock.calls.length

    await act(async () => saving.resolve())

    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    await waitFor(() =>
      expect(vi.mocked(managerClassApi.sessions).mock.calls.length).toBe(calls + 1),
    )
    await waitFor(() => expect(button(day, 'Sửa sức chứa')).toBeEnabled())
    expect(changeCapacity).toHaveBeenCalledTimes(1)
    expect(cancel).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-11e: đang chờ hủy buổi mà rời trang rồi quay lại thì không hủy được lần hai, bị từ chối thì trang vừa mở hiện nguyên câu của API', async () => {
    const cancelling = deferred<void>()
    const cancel = vi.spyOn(managerClassApi, 'cancelSession').mockReturnValue(cancelling.promise)
    const user = renderInApp()

    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Hủy buổi' }),
    )
    await leavePageAndReturn(user)

    const day = await dayA()
    await user.click(button(day, 'Hủy buổi'))
    expect(screen.queryByRole('tooltip')).not.toBeInTheDocument()

    await act(async () =>
      cancelling.reject(problem(422, 'Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.')),
    )

    expect(
      await screen.findByText('Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.'),
    ).toBeVisible()
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('TC-F8.7.1-08e: chủ chuỗi đổi chi nhánh rồi quay lại khi yêu cầu còn chờ thì buổi vẫn khóa và kết quả vẫn hiện', async () => {
    vi.spyOn(branchesApi, 'list').mockResolvedValue([branch(1), branch(2, 'INACTIVE')])
    vi.spyOn(managerClassApi, 'sessions').mockImplementation(async (filter) =>
      filter.branchId === 1 ? [session()] : [],
    )
    const saving = deferred<void>()
    const changeCapacity = vi
      .spyOn(managerClassApi, 'changeCapacity')
      .mockReturnValue(saving.promise)
    const user = renderPage('SUPER_ADMIN')
    await chooseTopBranch(1)

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await chooseTopBranch(2)
    expect(await screen.findByText('Không có buổi học trong khoảng ngày đã chọn.')).toBeVisible()
    await chooseTopBranch(1)

    const day = await dayA()
    expect(button(day, 'Hủy buổi')).toBeDisabled()
    expect(button(day, 'Đổi giờ')).toBeDisabled()

    await act(async () => saving.resolve())
    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    await waitFor(() => expect(button(day, 'Đổi giờ')).toBeEnabled())
    expect(changeCapacity).toHaveBeenCalledTimes(1)
  })

  it('TC-F8.7.1-07h: đang chờ lưu sức chứa mà bấm Xem lịch lại thì form đóng, buổi vẫn khóa và chỉ một yêu cầu được gửi', async () => {
    const saving = deferred<void>()
    const changeCapacity = vi
      .spyOn(managerClassApi, 'changeCapacity')
      .mockReturnValue(saving.promise)
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await user.click(screen.getByRole('button', { name: 'Xem lịch' }))

    const day = await dayA()
    expect(screen.queryByRole('form', { name: 'Sửa sức chứa' })).not.toBeInTheDocument()
    for (const name of ['Đổi giờ', 'Đổi phòng', 'Hủy buổi'])
      expect(button(day, name)).toBeDisabled()
    await user.click(button(day, 'Sửa sức chứa'))
    expect(screen.queryByRole('form', { name: 'Sửa sức chứa' })).not.toBeInTheDocument()

    await act(async () => saving.resolve())
    expect(await screen.findByText('Đã sửa sức chứa.')).toBeVisible()
    await waitFor(() => expect(button(day, 'Sửa sức chứa')).toBeEnabled())
    expect(changeCapacity).toHaveBeenCalledTimes(1)
  })

  it('TC-F8.7.1-05j: đang mở form sửa một lịch lặp mà ngừng chính lịch đó thì form đóng, không lưu được vào lịch đã ngừng', async () => {
    const reload = deferred<ReturnType<typeof page>>()
    vi.spyOn(managerClassApi, 'schedules')
      .mockResolvedValueOnce(page([schedule]))
      .mockReturnValueOnce(reload.promise)
    vi.spyOn(managerClassApi, 'deactivateSchedule').mockResolvedValue()
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    const card = await openSchedules(user)
    await user.click(button(card, 'Sửa'))
    expect(screen.getByRole('form', { name: 'Sửa lịch lặp' })).toBeInTheDocument()
    await user.click(button(card, 'Ngừng lịch'))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Ngừng lịch' }),
    )

    expect(await screen.findByText('Đã ngừng lịch lặp.')).toBeVisible()
    await waitFor(() =>
      expect(screen.queryByRole('form', { name: 'Sửa lịch lặp' })).not.toBeInTheDocument(),
    )

    await act(async () => reload.resolve(page([{ ...schedule, status: 'INACTIVE' }])))
    expect(screen.queryByRole('form', { name: 'Sửa lịch lặp' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Tạo lịch lặp' })).toBeEnabled()
    expect(update).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-05f: đang chờ lưu lịch lặp thì các ô của form đó khóa, gõ thêm không đổi giá trị đã gửi', async () => {
    const saving = deferred<void>()
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockReturnValue(saving.promise)
    const user = renderPage()

    await user.click(button(await openSchedules(user), 'Sửa'))
    const form = screen.getByRole('form', { name: 'Sửa lịch lặp' })
    const capacity = within(form).getByLabelText('Sức chứa')
    await user.clear(capacity)
    await user.type(capacity, '16')
    await user.click(within(form).getByRole('button', { name: 'Lưu lịch' }))

    await waitFor(() => expect(capacity).toBeDisabled())
    await user.type(capacity, '8')
    expect(capacity).toHaveValue(16)
    // Sự kiện nhập gửi thẳng tới ô đã khóa cũng không đổi nội dung đã gửi.
    fireEvent.change(capacity, { target: { value: '18' } })
    expect(capacity).toHaveValue(16)
    for (const label of ['Giờ bắt đầu', 'Giờ kết thúc', 'Hiệu lực từ', 'Tên lớp', 'Phòng'])
      expect(within(form).getByLabelText(label)).toBeDisabled()
    expect(within(form).getByRole('button', { name: 'Đóng' })).toBeDisabled()

    await act(async () => saving.resolve())
    expect(await screen.findByText('Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.')).toBeVisible()
    await waitFor(() =>
      expect(screen.queryByRole('form', { name: 'Sửa lịch lặp' })).not.toBeInTheDocument(),
    )
    expect(update).toHaveBeenCalledTimes(1)
    expect(update).toHaveBeenCalledWith(4, expect.objectContaining({ capacity: 16 }))
  })

  it('TC-F8.7.1-05g: lịch lặp có giờ lẻ giây, chỉ sửa sức chứa thì hai giờ gửi lại đúng chuỗi API đã trả', async () => {
    vi.spyOn(managerClassApi, 'schedules').mockResolvedValue(
      page([{ ...schedule, startTime: '18:00:30', endTime: '19:00:45' }]),
    )
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(button(await openSchedules(user), 'Sửa'))
    const capacity = screen.getByLabelText('Sức chứa')
    await user.clear(capacity)
    await user.type(capacity, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    await waitFor(() =>
      expect(update).toHaveBeenCalledWith(
        4,
        expect.objectContaining({ startTime: '18:00:30', endTime: '19:00:45', capacity: 18 }),
      ),
    )
  })

  it('TC-F8.7.1-02c: giờ kết thúc không sửa là 18:00:00, sửa giờ bắt đầu thành 18:00 thì báo giờ kết thúc phải sau giờ bắt đầu và không gửi', async () => {
    vi.spyOn(managerClassApi, 'schedules').mockResolvedValue(
      page([{ ...schedule, startTime: '17:00:00', endTime: '18:00:00' }]),
    )
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(button(await openSchedules(user), 'Sửa'))
    const start = screen.getByLabelText('Giờ bắt đầu')
    await user.clear(start)
    await user.type(start, '18:00')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    expect(await screen.findByText('Giờ kết thúc phải sau giờ bắt đầu.')).toBeVisible()
    expect(update).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-05h: ngừng lịch xong mà danh sách mới chưa về thì lịch đã hiện Đã ngừng và không còn nút Sửa', async () => {
    const reload = deferred<ReturnType<typeof page>>()
    vi.spyOn(managerClassApi, 'schedules')
      .mockResolvedValueOnce(page([schedule]))
      .mockReturnValueOnce(reload.promise)
    const deactivate = vi.spyOn(managerClassApi, 'deactivateSchedule').mockResolvedValue()
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    const card = await openSchedules(user)
    await user.click(button(card, 'Ngừng lịch'))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Ngừng lịch' }),
    )

    expect(await screen.findByText('Đã ngừng lịch lặp.')).toBeVisible()
    expect(within(card).getByText('Đã ngừng')).toBeVisible()
    expect(within(card).queryByRole('button', { name: /Sửa$/ })).not.toBeInTheDocument()
    expect(managerClassApi.schedules).toHaveBeenCalledTimes(2)

    await act(async () => reload.resolve(page([{ ...schedule, status: 'INACTIVE' }])))
    expect(await screen.findByText('Đã ngừng')).toBeVisible()
    expect(deactivate).toHaveBeenCalledTimes(1)
    expect(update).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-05i: lưu lịch lặp xong mà danh sách tải lại lỗi thì các lịch vẫn hiện, lịch vừa lưu khóa tới khi Thử lại tải được', async () => {
    const schedules = vi
      .spyOn(managerClassApi, 'schedules')
      .mockResolvedValueOnce(page([schedule]))
      .mockRejectedValueOnce(problem(503, 'Hệ thống đang bận, vui lòng thử lại.'))
      .mockResolvedValue(page([{ ...schedule, capacity: 18 }]))
    vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    const card = await openSchedules(user)
    await user.click(button(card, 'Sửa'))
    const capacity = screen.getByLabelText('Sức chứa')
    await user.clear(capacity)
    await user.type(capacity, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    expect(await screen.findByText('Hệ thống đang bận, vui lòng thử lại.')).toBeVisible()
    expect(screen.getByText('Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.')).toBeVisible()
    expect(card).toBeInTheDocument()
    expect(button(card, 'Sửa')).toBeDisabled()
    expect(button(card, 'Ngừng lịch')).toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))

    await waitFor(() => expect(schedules).toHaveBeenCalledTimes(3))
    await waitFor(() => expect(button(card, 'Sửa')).toBeEnabled())
    expect(within(card).getByText(/18 chỗ/)).toBeVisible()
  })

  it('TC-F8.7.1-01c: đang chờ tạo lịch lặp mà rời trang rồi quay lại thì không tạo được lần hai, tạo xong thì trang vừa mở báo kết quả', async () => {
    const creating = deferred<void>()
    const create = vi.spyOn(managerClassApi, 'createSchedule').mockReturnValue(creating.promise)
    const user = renderInApp()

    await openSchedules(user)
    await user.click(screen.getByRole('button', { name: 'Tạo lịch lặp' }))
    const form = screen.getByRole('form', { name: 'Tạo lịch lặp' })
    for (const [label, option] of [
      ['Tên lớp', 'Yoga'],
      ['Thứ', 'Thứ 3'],
      ['Phòng', 'Phòng A (20 chỗ)'],
      ['Huấn luyện viên', 'Lê Văn Huấn'],
    ]) {
      await user.click(within(form).getByRole('combobox', { name: label }))
      await user.click(await screen.findByTitle(option))
    }
    await user.type(within(form).getByLabelText('Giờ bắt đầu'), '08:00')
    await user.type(within(form).getByLabelText('Giờ kết thúc'), '09:00')
    await user.type(within(form).getByLabelText('Sức chứa'), '12')
    await user.type(within(form).getByLabelText('Hiệu lực từ'), '2026-12-08')
    await user.click(within(form).getByRole('button', { name: 'Lưu lịch' }))
    await waitFor(() => expect(create).toHaveBeenCalledTimes(1))

    await leavePageAndReturn(user)
    const card = await openSchedules(user)

    const open = screen.getByRole('button', { name: /Tạo lịch lặp$/ })
    await user.click(open)
    expect(screen.queryByRole('form', { name: 'Tạo lịch lặp' })).not.toBeInTheDocument()
    expect(button(card, 'Ngừng lịch')).toBeDisabled()

    await act(async () => creating.resolve())

    expect(await screen.findByText('Đã tạo lịch lặp.')).toBeVisible()
    await waitFor(() => expect(open).toBeEnabled())
    expect(create).toHaveBeenCalledTimes(1)
    expect(create).toHaveBeenCalledWith({
      classTypeId: 2,
      trainerId: 3,
      roomId: 1,
      dayOfWeek: 2,
      startTime: '08:00',
      endTime: '09:00',
      capacity: 12,
      validFrom: '2026-12-08',
      validTo: null,
    })
  })

  it('TC-F8.6.1-10c: đang chờ gỡ khóa mà rời trang rồi quay lại thì không gỡ được lần hai, gỡ xong thì trang vừa mở báo kết quả', async () => {
    vi.spyOn(membersApi, 'list').mockResolvedValue({
      content: [
        {
          id: 7,
          memberCode: 'HV000007',
          fullName: 'Trần Thị Mai',
          phone: '0900000007',
          email: null,
          status: 'ACTIVE',
          homeBranchId: 1,
          hasAvatar: false,
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    })
    const unlocking = deferred<void>()
    const unlock = vi.spyOn(managerClassApi, 'unlockBooking').mockReturnValue(unlocking.promise)
    const user = renderInApp()

    async function findMember() {
      await user.click(await screen.findByRole('tab', { name: 'Gỡ khóa đặt lớp' }))
      await user.type(screen.getByRole('searchbox', { name: 'Tìm hội viên' }), 'Mai{Enter}')
      return screen.findByRole('button', { name: /Gỡ khóa đặt lớp$/ })
    }
    await user.click(await findMember())
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Gỡ khóa' }),
    )
    await waitFor(() => expect(unlock).toHaveBeenCalledTimes(1))
    await leavePageAndReturn(user)

    await user.click(await findMember())
    expect(screen.queryByRole('tooltip')).not.toBeInTheDocument()

    await act(async () => unlocking.resolve())

    expect(await screen.findByText('Trần Thị Mai hiện không còn bị khóa đặt lớp.')).toBeVisible()
    expect(unlock).toHaveBeenCalledTimes(1)
  })

  it('TC-F8.6.1-06h: API phòng lỗi (503) thì quản lý vẫn thấy lịch buổi học và mở được Sửa điểm danh, đổi phòng dùng được sau khi Thử lại', async () => {
    vi.spyOn(managerClassApi, 'rooms').mockRejectedValueOnce(
      problem(503, 'Hệ thống đang bận, vui lòng thử lại.'),
    )
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ id: 21, startAt: '2026-12-03T11:00:00Z', endAt: '2026-12-03T12:00:00Z' }),
      session(),
    ])
    const changeRoom = vi.spyOn(managerClassApi, 'changeRoom').mockResolvedValue()
    const user = renderPage()

    expect(await screen.findByRole('link', { name: 'Sửa điểm danh' })).toHaveAttribute(
      'href',
      '/classes/21/diem-danh',
    )
    // Quản lý luôn nhận chi nhánh mình, nên lịch không cần biết chi nhánh từ danh sách phòng.
    expect(managerClassApi.sessions).toHaveBeenCalledWith({ from: '2026-11-27', to: '2026-12-18' })
    expect(await screen.findByText('Chưa tải được danh sách phòng.')).toBeVisible()

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    await waitFor(() =>
      expect(screen.queryByText('Chưa tải được danh sách phòng.')).not.toBeInTheDocument(),
    )
    await user.click(screen.getByRole('button', { name: 'Đổi phòng' }))
    await user.click(screen.getByRole('combobox', { name: 'Phòng mới' }))
    await user.click(await screen.findByTitle('Phòng B (25 chỗ)'))
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() => expect(changeRoom).toHaveBeenCalledWith(30, 2))
  })

  it('TC-F8.7.1-10k: lịch tải lại trong lúc form đổi giờ đang mở thì ô chưa sửa hiện và gửi giá trị mới của buổi, ô đã sửa giữ nguyên', async () => {
    const saving = deferred<void>()
    vi.spyOn(managerClassApi, 'sessions')
      .mockResolvedValueOnce([session(), sessionB])
      .mockResolvedValue([session(), { ...sessionB, endAt: '2026-12-06T12:30:00Z' }])
    vi.spyOn(managerClassApi, 'changeCapacity').mockReturnValue(saving.promise)
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(button(await dayA(), 'Sửa sức chứa'))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    await user.click(button(await dayB(), 'Đổi giờ'))
    const form = () => screen.getByRole('form', { name: 'Đổi giờ' })
    const start = within(form()).getByLabelText('Bắt đầu')
    await user.clear(start)
    await user.type(start, '17:30')
    expect(within(form()).getByLabelText('Kết thúc')).toHaveValue('19:00')
    await act(async () => saving.resolve())

    // Người khác đã đổi giờ kết thúc thành 19:30: ô này theo buổi mới, ô giờ bắt đầu vừa sửa vẫn là 17:30.
    await waitFor(() => expect(within(form()).getByLabelText('Kết thúc')).toHaveValue('19:30'))
    expect(within(form()).getByLabelText('Bắt đầu')).toHaveValue('17:30')
    await user.click(within(form()).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        31,
        '2026-12-06T17:30:00+07:00',
        '2026-12-06T12:30:00Z',
      ),
    )
  })

  it('TC-F8.7.1-05k: lịch tải lại trong lúc form sửa lịch lặp đang mở thì ô chưa sửa hiện và gửi giá trị mới của lịch, ô đã sửa giữ nguyên', async () => {
    const other = { ...schedule, id: 5, dayOfWeek: 2 }
    vi.spyOn(managerClassApi, 'schedules')
      .mockResolvedValueOnce(page([schedule, other]))
      .mockResolvedValue(page([{ ...schedule, endTime: '19:30:00', capacity: 12 }, other]))
    vi.spyOn(managerClassApi, 'deactivateSchedule').mockResolvedValue()
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('tab', { name: 'Lịch lặp' }))
    const [first, second] = await screen.findAllByRole('article')
    await waitFor(() => expect(button(first, 'Sửa')).toBeEnabled())
    await user.click(button(first, 'Sửa'))
    const start = screen.getByLabelText('Giờ bắt đầu')
    await user.clear(start)
    await user.type(start, '17:30')
    await user.click(button(second, 'Ngừng lịch'))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Ngừng lịch' }),
    )

    // Lịch tải lại đã có giờ kết thúc 19:30 và sức chứa 12: hai ô chưa sửa theo lịch mới.
    await waitFor(() => expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('19:30'))
    expect(screen.getByLabelText('Sức chứa')).toHaveValue(12)
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('17:30')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    await waitFor(() =>
      expect(update).toHaveBeenCalledWith(
        4,
        expect.objectContaining({ startTime: '17:30', endTime: '19:30:00', capacity: 12 }),
      ),
    )
  })

  it('TC-F8.7.1-10l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hiện của buổi có giây lẻ thì gửi giờ vừa nhập, không gửi lại giây cũ', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ startAt: '2026-12-05T11:00:30Z' }),
    ])
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    const start = within(form).getByLabelText('Bắt đầu')
    await user.clear(start)
    await user.type(start, '18:01')
    await user.clear(start)
    await user.type(start, '18:00')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))

    await waitFor(() =>
      expect(changeTime).toHaveBeenCalledWith(
        30,
        '2026-12-05T18:00:00+07:00',
        '2026-12-05T12:00:00Z',
      ),
    )
  })

  it('TC-F8.7.1-05l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hiện của lịch có giây lẻ thì gửi giờ vừa nhập, giờ không sửa vẫn gửi lại nguyên chuỗi API', async () => {
    vi.spyOn(managerClassApi, 'schedules').mockResolvedValue(
      page([{ ...schedule, startTime: '18:00:30', endTime: '19:00:45' }]),
    )
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(button(await openSchedules(user), 'Sửa'))
    const start = screen.getByLabelText('Giờ bắt đầu')
    await user.clear(start)
    await user.type(start, '18:01')
    await user.clear(start)
    await user.type(start, '18:00')
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))

    await waitFor(() =>
      expect(update).toHaveBeenCalledWith(
        4,
        expect.objectContaining({ startTime: '18:00', endTime: '19:00:45' }),
      ),
    )
  })

  it('TC-F8.7.1-10m: nhập năm 5 chữ số vào ngày của form đổi giờ thì báo ngày không hợp lệ, không ném lỗi và không gửi', async () => {
    const changeTime = vi.spyOn(managerClassApi, 'changeTime').mockResolvedValue()
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Đổi giờ' }))
    const form = screen.getByRole('form', { name: 'Đổi giờ' })
    fireEvent.change(within(form).getByLabelText('Ngày mới'), { target: { value: '10000-12-05' } })
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))
    expect(await screen.findByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).toBeVisible()

    fireEvent.change(within(form).getByLabelText('Ngày mới'), { target: { value: '2026-12-05' } })
    fireEvent.change(within(form).getByLabelText('Ngày kết thúc'), {
      target: { value: '10000-12-05' },
    })
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))
    expect(await screen.findByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).toBeVisible()
    expect(changeTime).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-02d: nhập năm 5 chữ số vào ngày của form lịch lặp thì báo ngày không hợp lệ và không gửi', async () => {
    const update = vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    const user = renderPage()

    await user.click(button(await openSchedules(user), 'Sửa'))
    fireEvent.change(screen.getByLabelText('Hiệu lực từ'), { target: { value: '10000-12-05' } })
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))
    expect(await screen.findByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).toBeVisible()

    fireEvent.change(screen.getByLabelText('Hiệu lực từ'), { target: { value: '2026-12-01' } })
    fireEvent.change(screen.getByLabelText('Đến ngày (có thể bỏ trống)'), {
      target: { value: '10000-12-05' },
    })
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))
    expect(await screen.findByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).toBeVisible()
    expect(update).not.toHaveBeenCalled()
  })

  it('TC-F8.7.1-07i, TC-F8.7.1-11f: kết quả sửa sức chứa và hủy buổi, thành công hay bị từ chối, đều ghi rõ buổi nào của chi nhánh nào', async () => {
    vi.spyOn(managerClassApi, 'changeCapacity').mockResolvedValue()
    vi.spyOn(managerClassApi, 'cancelSession').mockRejectedValue(
      problem(422, 'Buổi đã có người điểm danh.'),
    )
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await typeCapacity(user, '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    const saved = await screen.findByText('Đã sửa sức chứa.')
    expect(saved.closest('.ant-alert')).toHaveTextContent(
      'Lượt sửa sức chứa buổi Yoga (Chi nhánh 1) lúc 18:00–19:00 ngày 05/12/2026',
    )

    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Hủy buổi' }),
    )
    const refused = await screen.findByText('Buổi đã có người điểm danh.')
    expect(refused.closest('.ant-alert')).toHaveTextContent(
      'Lượt hủy buổi Yoga (Chi nhánh 1) lúc 18:00–19:00 ngày 05/12/2026',
    )
  })

  it('TC-F8.7.1-05m, TC-F8.6.1-10d: kết quả lưu, ngừng lịch lặp và gỡ khóa đặt lớp đều ghi rõ lịch hoặc hội viên nào; lịch có giây lẻ hiện cả giây', async () => {
    vi.spyOn(managerClassApi, 'schedules').mockResolvedValue(
      page([{ ...schedule, startTime: '18:00:30', endTime: '19:00:45' }]),
    )
    vi.spyOn(managerClassApi, 'updateSchedule').mockResolvedValue()
    vi.spyOn(managerClassApi, 'deactivateSchedule').mockRejectedValue(
      problem(422, 'Lịch đã ngừng từ trước.'),
    )
    vi.spyOn(managerClassApi, 'unlockBooking').mockResolvedValue()
    vi.spyOn(membersApi, 'list').mockResolvedValue({
      content: [
        {
          id: 7,
          memberCode: 'HV000007',
          fullName: 'Trần Thị Mai',
          phone: '0900000007',
          email: null,
          status: 'ACTIVE',
          homeBranchId: 1,
          hasAvatar: false,
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    })
    const user = renderPage()

    const card = await openSchedules(user)
    expect(card).toHaveTextContent('18:00:30–19:00:45')
    await user.click(button(card, 'Sửa'))
    await user.click(screen.getByRole('button', { name: 'Lưu lịch' }))
    const saved = await screen.findByText('Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.')
    expect(saved.closest('.ant-alert')).toHaveTextContent(
      'Lượt sửa lịch lặp Yoga · Thứ 7 18:00:30–19:00:45',
    )

    await user.click(
      button(await screen.findByRole('article', { name: 'Yoga · Thứ 7' }), 'Ngừng lịch'),
    )
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Ngừng lịch' }),
    )
    const refused = await screen.findByText('Lịch đã ngừng từ trước.')
    expect(refused.closest('.ant-alert')).toHaveTextContent(
      'Lượt ngừng lịch lặp Yoga · Thứ 7 18:00:30–19:00:45',
    )

    await user.click(screen.getByRole('tab', { name: 'Gỡ khóa đặt lớp' }))
    await user.type(screen.getByRole('searchbox', { name: 'Tìm hội viên' }), 'Mai{Enter}')
    await user.click(await screen.findByRole('button', { name: /Gỡ khóa đặt lớp$/ }))
    await user.click(
      within(await screen.findByRole('tooltip')).getByRole('button', { name: 'Gỡ khóa' }),
    )
    const unlocked = await screen.findByText('Trần Thị Mai hiện không còn bị khóa đặt lớp.')
    expect(unlocked.closest('.ant-alert')).toHaveTextContent(
      'Lượt gỡ khóa đặt lớp của Trần Thị Mai (HV000007)',
    )
  })

  it('TC-F8.7.1-13b: thẻ buổi hiện sĩ số và form sửa sức chứa điền sẵn giá trị cũ kèm giới hạn chỗ đang chiếm', async () => {
    vi.spyOn(managerClassApi, 'sessions').mockResolvedValue([
      session({ capacity: 20, occupied: 7 }),
    ])
    const changeCapacity = vi.spyOn(managerClassApi, 'changeCapacity').mockResolvedValue()
    const user = renderPage()

    expect(await screen.findByText('Sĩ số 7/20')).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'Sửa sức chứa' }))
    const form = screen.getByRole('form', { name: 'Sửa sức chứa' })
    expect(within(form).getByLabelText('Sức chứa mới')).toHaveValue(20)
    expect(within(form).getByText('Không thấp hơn 7 chỗ đang chiếm.')).toBeVisible()

    await typeCapacity(user, '6')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))
    expect(
      await within(form).findByText('Sức chứa mới không được thấp hơn 7 chỗ đang chiếm.'),
    ).toBeVisible()
    expect(changeCapacity).not.toHaveBeenCalled()

    await typeCapacity(user, '7')
    await user.click(within(form).getByRole('button', { name: 'Lưu thay đổi' }))
    await waitFor(() => expect(changeCapacity).toHaveBeenCalledWith(30, 7))
  })
})
