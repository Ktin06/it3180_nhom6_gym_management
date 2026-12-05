import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import * as auth from '../../../auth/useAuth'
import { membersApi } from '../../members/api/members'
import { classApi, type CalendarSession } from '../class-api'
import * as classTime from '../class-time'
import { managerClassApi, type ClassSchedule } from '../manager-class-api'
import { ManagerClassesPage } from './ManagerClassesPage'

// 10:00 thứ Sáu 04/12/2026 giờ Việt Nam.
const NOW = new Date('2026-12-04T03:00:00Z')

function session(overrides: Partial<CalendarSession> = {}): CalendarSession {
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
      <ManagerClassesPage />
    </MemoryRouter>,
  )
  return userEvent.setup()
}

beforeEach(() => {
  vi.spyOn(classTime, 'useClassClock').mockReturnValue(NOW)
  vi.spyOn(classApi, 'publicCalendar').mockResolvedValue([session()])
  vi.spyOn(classApi, 'branches').mockResolvedValue([{ id: 1, name: 'Chi nhánh 1' }])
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
        '2026-12-05T19:00:00+07:00',
      ),
    )
    expect(await screen.findByText('Đã đổi giờ buổi học, chỗ đã đặt được giữ.')).toBeVisible()
    expect(classApi.publicCalendar).toHaveBeenCalledTimes(2)
  })

  it('TC-F8.7.1-07b: sức chứa bị từ chối thì hiện nguyên câu của API', async () => {
    vi.spyOn(managerClassApi, 'changeCapacity').mockRejectedValue(
      problem(422, 'Sức chứa vượt sức chứa phòng (20 chỗ).'),
    )
    const user = renderPage()

    await user.click(await screen.findByRole('button', { name: 'Sửa sức chứa' }))
    await user.type(screen.getByLabelText('Sức chứa mới'), '30')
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
    vi.spyOn(classApi, 'publicCalendar').mockResolvedValue([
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
    vi.spyOn(classApi, 'publicCalendar').mockResolvedValue([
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

  it('TC-F8.7.1-08d: chủ chuỗi chỉ có phần buổi học, không có lịch lặp hay gỡ khóa', async () => {
    renderPage('SUPER_ADMIN')

    expect(await screen.findByRole('button', { name: 'Đổi phòng' })).toBeVisible()
    expect(managerClassApi.rooms).toHaveBeenCalledWith(1)
    expect(screen.queryByRole('tab')).not.toBeInTheDocument()
    expect(managerClassApi.schedules).not.toHaveBeenCalled()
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
        startTime: '18:00',
        endTime: '19:00',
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
    await user.type(screen.getByLabelText('Sức chứa mới'), '18')
    await user.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))
    const from = screen.getByLabelText('Từ ngày')
    await user.clear(from)
    await user.type(from, '2026-12-01')
    await user.click(screen.getByRole('button', { name: 'Xem lịch' }))
    await act(async () => finish())

    await waitFor(() => expect(classApi.publicCalendar).toHaveBeenCalledTimes(3))
    expect(classApi.publicCalendar).toHaveBeenLastCalledWith(
      expect.objectContaining({ from: '2026-12-01', branchId: 1 }),
    )
  })

  it('TC-F8.7.1-10d: mở form đổi buổi khác khi đang chờ lưu thì lưu xong vẫn giữ form và giờ vừa nhập', async () => {
    const calendar = vi
      .spyOn(classApi, 'publicCalendar')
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
    await user.type(screen.getByLabelText('Sức chứa mới'), '18')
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
})
