import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { describe, expect, it, vi } from 'vitest'
import type {
  ClassSessionScheduleItem,
  PtSessionScheduleItem,
  TrainerScheduleGateway,
  TrainerScheduleResponse,
} from '../types/trainer'
import { TrainerSchedulePage } from './TrainerSchedulePage'

// 12:00 thứ Năm 03/12/2026 giờ Việt Nam; tuần hiện tại là 30/11 – 06/12.
const NOW = () => new Date('2026-12-03T05:00:00Z')

function axiosProblem(status: number, detail: string) {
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

function pt(overrides: Partial<PtSessionScheduleItem> = {}): PtSessionScheduleItem {
  return {
    id: 1,
    memberId: 5,
    memberCode: 'HV000005',
    memberName: 'Nguyễn Văn An',
    membershipId: 2,
    branchId: 1,
    startAt: '2026-12-03T02:00:00Z',
    endAt: '2026-12-03T03:00:00Z',
    status: 'BOOKED',
    note: null,
    ...overrides,
  }
}

function classSession(overrides: Partial<ClassSessionScheduleItem> = {}): ClassSessionScheduleItem {
  return {
    id: 30,
    classScheduleId: 4,
    branchId: 1,
    classTypeId: 2,
    classTypeName: 'Yoga',
    roomId: 1,
    roomName: 'Phòng A',
    occurrenceDate: '2026-12-03',
    startAt: '2026-12-03T11:00:00Z',
    endAt: '2026-12-03T12:00:00Z',
    originalStartAt: null,
    capacity: 20,
    status: 'SCHEDULED',
    ...overrides,
  }
}

function schedule(overrides: Partial<TrainerScheduleResponse> = {}): TrainerScheduleResponse {
  return {
    trainerId: 3,
    branchId: 1,
    from: '2026-11-30',
    to: '2026-12-06',
    availabilities: [
      {
        id: 10,
        trainerId: 3,
        branchId: 1,
        dayOfWeek: 4,
        startTime: '08:00:00',
        endTime: '12:00:00',
        createdAt: '2026-11-20T01:00:00Z',
        updatedAt: '2026-11-20T01:00:00Z',
      },
    ],
    ptSessions: [pt()],
    classSessions: [classSession()],
    ...overrides,
  }
}

function makeGateway(overrides: Partial<TrainerScheduleGateway> = {}): TrainerScheduleGateway {
  return {
    getSchedule: vi.fn(async () => schedule()),
    confirmPtSession: vi.fn(async (id) => ({
      id,
      memberId: 5,
      status: 'DONE' as const,
      remainingSessions: 4,
    })),
    markPtSessionNoShow: vi.fn(async (id) => ({
      id,
      memberId: 5,
      status: 'NO_SHOW' as const,
      remainingSessions: 4,
    })),
    ...overrides,
  }
}

const day = (label: string) => screen.findByRole('region', { name: `Lịch ngày ${label}` })

describe('TrainerSchedulePage (Lịch dạy – M-02, UC-F9.1, UC-F9.3)', () => {
  it('TC-F9.1.1-09b: xem tuần hiện tại gồm khung rảnh, buổi PT và buổi lớp nhóm; đổi tuần gọi đúng khoảng ngày thứ Hai – Chủ nhật', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    render(<TrainerSchedulePage api={api} now={NOW} />)

    const thursday = await day('03/12/2026')
    expect(api.getSchedule).toHaveBeenCalledWith({ from: '2026-11-30', to: '2026-12-06' })
    expect(screen.getByText('Tuần 30/11/2026 – 06/12/2026')).toBeInTheDocument()
    expect(within(thursday).getByText('08:00–12:00')).toBeInTheDocument()
    expect(within(thursday).getByText('Nguyễn Văn An (HV000005)')).toBeInTheDocument()
    expect(within(thursday).getByText('09:00–10:00')).toBeInTheDocument()
    expect(within(thursday).getByText('Yoga · Phòng A')).toBeInTheDocument()
    expect(within(thursday).getByText('18:00–19:00')).toBeInTheDocument()
    expect(within(await day('01/12/2026')).getByText('Không có buổi dạy')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Tuần sau/ }))
    await waitFor(() =>
      expect(api.getSchedule).toHaveBeenLastCalledWith({ from: '2026-12-07', to: '2026-12-13' }),
    )
    await user.click(await screen.findByRole('button', { name: 'Tuần này' }))
    await waitFor(() =>
      expect(api.getSchedule).toHaveBeenLastCalledWith({ from: '2026-11-30', to: '2026-12-06' }),
    )
  })

  it('TC-F9.3.1-01c: buổi PT đã tới giờ trong ngày có nút Đã diễn ra; xác nhận gọi PATCH confirm, báo thành công và tải lại lịch', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule())
        .mockResolvedValueOnce(schedule({ ptSessions: [pt({ status: 'DONE' })] })),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    await user.click(await screen.findByRole('button', { name: 'Đã diễn ra' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }))

    expect(api.confirmPtSession).toHaveBeenCalledWith(1)
    expect(
      await screen.findByText('Đã xác nhận buổi PT với Nguyễn Văn An đã diễn ra.'),
    ).toBeInTheDocument()
    const thursday = await day('03/12/2026')
    await waitFor(() => expect(within(thursday).getByText('Đã diễn ra')).toBeInTheDocument())
    expect(
      within(thursday).queryByRole('button', { name: 'Hội viên vắng' }),
    ).not.toBeInTheDocument()
    expect(api.getSchedule).toHaveBeenCalledTimes(2)
  })

  it('TC-F9.3.1-08d: nút Hội viên vắng gọi PATCH no-show và báo đã ghi vắng', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    render(<TrainerSchedulePage api={api} now={NOW} />)

    await user.click(await screen.findByRole('button', { name: 'Hội viên vắng' }))
    await user.click(await screen.findByRole('button', { name: 'Ghi vắng' }))

    expect(api.markPtSessionNoShow).toHaveBeenCalledWith(1)
    expect(api.confirmPtSession).not.toHaveBeenCalled()
    expect(await screen.findByText('Đã ghi Nguyễn Văn An vắng mặt buổi PT.')).toBeInTheDocument()
  })

  it('TC-F9.3.1-03b: buổi PT chưa tới giờ bắt đầu thì không hiện nút xác nhận hay ghi vắng', async () => {
    const api = makeGateway({
      getSchedule: vi.fn(async () =>
        schedule({
          ptSessions: [pt({ startAt: '2026-12-03T09:00:00Z', endAt: '2026-12-03T10:00:00Z' })],
          classSessions: [],
        }),
      ),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    const thursday = await day('03/12/2026')
    expect(within(thursday).getByText('16:00–17:00')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Đã diễn ra' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Hội viên vắng' })).not.toBeInTheDocument()
  })

  it('TC-F9.3.1-09f: buổi PT BOOKED đã qua 23:59 ngày tập thì ẩn nút và báo liên hệ quản lý chi nhánh', async () => {
    const api = makeGateway({
      getSchedule: vi.fn(async () =>
        schedule({
          ptSessions: [pt({ startAt: '2026-12-02T16:00:00Z', endAt: '2026-12-02T17:00:00Z' })],
          classSessions: [],
        }),
      ),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    const wednesday = await day('02/12/2026')
    expect(
      within(wednesday).getByText('Đã quá hạn xác nhận, liên hệ quản lý chi nhánh.'),
    ).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Đã diễn ra' })).not.toBeInTheDocument()
  })

  it('TC-F9.3.1-05f: thao tác khác vừa cập nhật buổi (409) thì hiện đúng câu API và tải lại lịch', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      confirmPtSession: vi
        .fn()
        .mockRejectedValueOnce(
          axiosProblem(
            409,
            'Buổi PT vừa được một thao tác khác cập nhật. Vui lòng tải lại danh sách buổi.',
          ),
        ),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    await user.click(await screen.findByRole('button', { name: 'Đã diễn ra' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }))

    expect(
      await screen.findByText(
        'Buổi PT vừa được một thao tác khác cập nhật. Vui lòng tải lại danh sách buổi.',
      ),
    ).toBeInTheDocument()
    await waitFor(() => expect(api.getSchedule).toHaveBeenCalledTimes(2))
  })

  it('TC-F9.1.1-11d: người không phải PT mở lịch dạy thì hiện đúng câu 403', async () => {
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockRejectedValue(axiosProblem(403, 'Bạn không có quyền thực hiện thao tác này.')),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    expect(
      await screen.findByText('Bạn không có quyền thực hiện thao tác này.'),
    ).toBeInTheDocument()
  })

  it('TC-F9.3.1-03c: trang mở sẵn tự hiện nút khi tới giờ bắt đầu và tự ẩn khi qua 00:00 giờ Việt Nam', async () => {
    // 11:59:55 giờ Việt Nam, buổi PT bắt đầu lúc 12:00.
    vi.useFakeTimers({ shouldAdvanceTime: true })
    vi.setSystemTime(new Date('2026-12-03T04:59:55Z'))
    try {
      const api = makeGateway({
        getSchedule: vi.fn(async () =>
          schedule({
            ptSessions: [pt({ startAt: '2026-12-03T05:00:00Z', endAt: '2026-12-03T06:00:00Z' })],
            classSessions: [],
          }),
        ),
      })
      render(<TrainerSchedulePage api={api} />)
      await day('03/12/2026')
      expect(screen.queryByRole('button', { name: 'Đã diễn ra' })).not.toBeInTheDocument()

      await act(() => vi.advanceTimersByTimeAsync(20_000))
      expect(screen.getByRole('button', { name: 'Đã diễn ra' })).toBeInTheDocument()
      expect(screen.getByRole('button', { name: 'Hội viên vắng' })).toBeInTheDocument()

      vi.setSystemTime(new Date('2026-12-03T16:59:55Z'))
      await act(() => vi.advanceTimersByTimeAsync(20_000))
      expect(screen.queryByRole('button', { name: 'Đã diễn ra' })).not.toBeInTheDocument()
      expect(
        screen.getByText('Đã quá hạn xác nhận, liên hệ quản lý chi nhánh.'),
      ).toBeInTheDocument()
      expect(api.getSchedule).toHaveBeenCalledTimes(1)
    } finally {
      vi.useRealTimers()
    }
  })

  it('TC-F9.3.1-01e: đổi tuần khi đang chờ xác nhận thì tải lại đúng tuần vừa chọn', async () => {
    const user = userEvent.setup()
    let finish = () => {}
    const api = makeGateway({
      confirmPtSession: vi.fn<TrainerScheduleGateway['confirmPtSession']>(
        (id) =>
          new Promise((resolve) => {
            finish = () => resolve({ id, memberId: 5, status: 'DONE', remainingSessions: 4 })
          }),
      ),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    await user.click(await screen.findByRole('button', { name: 'Đã diễn ra' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }))
    await user.click(screen.getByRole('button', { name: /Tuần sau/ }))
    await act(async () => finish())

    await waitFor(() => expect(api.getSchedule).toHaveBeenCalledTimes(3))
    expect(api.getSchedule).toHaveBeenLastCalledWith({ from: '2026-12-07', to: '2026-12-13' })
    expect(screen.getByText('Tuần 07/12/2026 – 13/12/2026')).toBeInTheDocument()
  })

  it('TC-F9.3.1-01f: buổi A đang chờ xác nhận thì vẫn khóa dù buổi B xong trước, không gửi được kết quả thứ hai cho A', async () => {
    const user = userEvent.setup()
    const finish = new Map<number, () => void>()
    const api = makeGateway({
      getSchedule: vi.fn(async () =>
        schedule({
          ptSessions: [
            pt(),
            pt({
              id: 2,
              memberName: 'Trần Thị Bình',
              memberCode: 'HV000006',
              startAt: '2026-12-03T03:00:00Z',
              endAt: '2026-12-03T04:00:00Z',
            }),
          ],
        }),
      ),
      confirmPtSession: vi.fn<TrainerScheduleGateway['confirmPtSession']>(
        (id) =>
          new Promise((resolve) => {
            finish.set(id, () => resolve({ id, memberId: 5, status: 'DONE', remainingSessions: 4 }))
          }),
      ),
    })
    render(<TrainerSchedulePage api={api} now={NOW} />)

    const item = async (name: string) =>
      (await screen.findByText(name)).closest('li') as HTMLElement
    const sessionA = await item('Nguyễn Văn An (HV000005)')
    const sessionB = await item('Trần Thị Bình (HV000006)')

    await user.click(within(sessionA).getByRole('button', { name: 'Đã diễn ra' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận' }))
    await user.click(within(sessionB).getByRole('button', { name: 'Đã diễn ra' }))
    const confirmButtons = await screen.findAllByRole('button', { name: 'Xác nhận' })
    await user.click(confirmButtons[confirmButtons.length - 1])
    expect(api.confirmPtSession).toHaveBeenCalledTimes(2)
    await act(async () => finish.get(2)?.())

    const noShowA = within(await item('Nguyễn Văn An (HV000005)')).getByRole('button', {
      name: 'Hội viên vắng',
    })
    expect(noShowA).toBeDisabled()
    await user.click(noShowA)
    expect(screen.queryByRole('button', { name: 'Ghi vắng' })).not.toBeInTheDocument()
    expect(api.markPtSessionNoShow).not.toHaveBeenCalled()

    await act(async () => finish.get(1)?.())
    await waitFor(async () =>
      expect(
        within(await item('Nguyễn Văn An (HV000005)')).getByRole('button', {
          name: 'Hội viên vắng',
        }),
      ).not.toBeDisabled(),
    )
  })

  it('TC-F9.1.1-09c: trang mở sẵn qua 00:00 thứ Hai thì nút Tuần này đưa tới tuần mới', async () => {
    // 23:59:55 Chủ nhật 06/12/2026 giờ Việt Nam.
    vi.useFakeTimers({ shouldAdvanceTime: true })
    vi.setSystemTime(new Date('2026-12-06T16:59:55Z'))
    try {
      const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
      const api = makeGateway()
      render(<TrainerSchedulePage api={api} />)
      await day('03/12/2026')
      expect(screen.getByRole('button', { name: 'Tuần này' })).toBeDisabled()

      await act(() => vi.advanceTimersByTimeAsync(20_000))
      await user.click(screen.getByRole('button', { name: 'Tuần này' }))

      await waitFor(() =>
        expect(api.getSchedule).toHaveBeenLastCalledWith({ from: '2026-12-07', to: '2026-12-13' }),
      )
      expect(screen.getByText('Tuần 07/12/2026 – 13/12/2026')).toBeInTheDocument()
    } finally {
      vi.useRealTimers()
    }
  })
})
