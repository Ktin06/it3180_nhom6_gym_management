import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import type {
  TrainerAvailability,
  TrainerAvailabilityGateway,
  TrainerScheduleGateway,
  TrainerScheduleResponse,
} from '../types/trainer'
import { TrainerAvailabilityPage } from './TrainerAvailabilityPage'
import { TrainerSchedulePage } from './TrainerSchedulePage'

function axiosProblem(status: number, detail: string, errors?: Record<string, string>) {
  const error = new AxiosError('Request failed')
  error.response = {
    status,
    data: errors ? { status, detail, errors } : { status, detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return error
}

function slot(overrides: Partial<TrainerAvailability> = {}): TrainerAvailability {
  return {
    id: 10,
    trainerId: 3,
    branchId: 1,
    dayOfWeek: 2,
    startTime: '08:00:00',
    endTime: '12:00:00',
    createdAt: '2026-11-20T01:00:00Z',
    updatedAt: '2026-11-20T01:00:00Z',
    ...overrides,
  }
}

function schedule(availabilities: TrainerAvailability[]): TrainerScheduleResponse {
  return {
    trainerId: 3,
    branchId: 1,
    from: '2026-12-03',
    to: '2026-12-10',
    availabilities,
    ptSessions: [],
    classSessions: [],
  }
}

function makeGateway(
  overrides: Partial<TrainerAvailabilityGateway> = {},
): TrainerAvailabilityGateway {
  return {
    getSchedule: vi.fn(async () => schedule([slot()])),
    createAvailability: vi.fn(async (input) => slot({ id: 11, ...input })),
    updateAvailability: vi.fn(async (id, input) => slot({ id, ...input })),
    deleteAvailability: vi.fn(async () => undefined),
    ...overrides,
  }
}

async function chooseDay(user: ReturnType<typeof userEvent.setup>, label: string) {
  await user.click(screen.getByRole('combobox', { name: 'Thứ' }))
  await user.click(await screen.findByTitle(label))
}

function setTime(name: 'Giờ bắt đầu' | 'Giờ kết thúc', value: string) {
  fireEvent.change(screen.getByLabelText(name), { target: { value } })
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

/** Hai màn của huấn luyện viên dưới cùng một router như trong ứng dụng, để thử ca chuyển màn rồi quay lại. */
function renderTrainerPages(
  api: TrainerAvailabilityGateway,
  scheduleApi: TrainerScheduleGateway = {
    getSchedule: vi.fn(async () => schedule([])),
    confirmPtSession: vi.fn(),
    markPtSessionNoShow: vi.fn(),
  },
) {
  render(
    <MemoryRouter initialEntries={['/pt/lich-ranh']}>
      <nav>
        <Link to="/pt/lich-ranh">Lịch rảnh</Link>
        <Link to="/pt/lich-day">Lịch dạy PT</Link>
      </nav>
      <Routes>
        <Route path="/pt/lich-ranh" element={<TrainerAvailabilityPage api={api} />} />
        <Route path="/pt/lich-day" element={<TrainerSchedulePage api={scheduleApi} />} />
      </Routes>
    </MemoryRouter>,
  )
}

async function openSchedulePage(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByRole('link', { name: 'Lịch dạy PT' }))
  await screen.findByRole('heading', { name: /Lịch dạy/ })
}

async function leaveAndReturn(user: ReturnType<typeof userEvent.setup>) {
  await openSchedulePage(user)
  await user.click(screen.getByRole('link', { name: 'Lịch rảnh' }))
}

const slotForm = () => screen.getByRole('form', { name: 'Khung giờ rảnh' })

describe('TrainerAvailabilityPage (Lịch rảnh – M-01, UC-F9.1)', () => {
  it('TC-F9.1.1-01c: hiện khung rảnh theo thứ, thêm khung hợp lệ gửi đúng thứ và giờ, không gửi mã PT, rồi tải lại', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot({ id: 12, dayOfWeek: 4 }), slot()]))
        .mockResolvedValueOnce(
          schedule([
            slot(),
            slot({ id: 11, dayOfWeek: 3, startTime: '14:00:00', endTime: '16:00:00' }),
          ]),
        ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    const tuesday = await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })
    expect(within(tuesday).getByText('08:00–12:00')).toBeInTheDocument()
    expect(screen.getByRole('list', { name: 'Khung rảnh Thứ Năm' })).toBeInTheDocument()

    await chooseDay(user, 'Thứ Tư')
    setTime('Giờ bắt đầu', '14:00')
    setTime('Giờ kết thúc', '16:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))

    await waitFor(() =>
      expect(api.createAvailability).toHaveBeenCalledWith({
        dayOfWeek: 3,
        startTime: '14:00',
        endTime: '16:00',
      }),
    )
    expect(await screen.findByText('Đã thêm khung giờ rảnh.')).toBeInTheDocument()
    expect(await screen.findByRole('list', { name: 'Khung rảnh Thứ Tư' })).toBeInTheDocument()
    expect(api.getSchedule).toHaveBeenCalledTimes(2)
  })

  it('TC-F9.1.1-02b: thiếu thứ hoặc giờ kết thúc không sau giờ bắt đầu thì báo dưới đúng ô, không gọi API; lỗi 400 của API hiện dưới đúng ô', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      createAvailability: vi.fn().mockRejectedValueOnce(
        axiosProblem(400, 'Dữ liệu không hợp lệ.', {
          dayOfWeek: 'Thứ phải từ 1 (thứ Hai) đến 7 (Chủ nhật).',
        }),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)
    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })

    setTime('Giờ bắt đầu', '12:00')
    setTime('Giờ kết thúc', '12:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))

    expect(screen.getByText('Vui lòng chọn thứ trong tuần.')).toBeInTheDocument()
    expect(screen.getByText('Giờ kết thúc phải sau giờ bắt đầu.')).toBeInTheDocument()
    expect(api.createAvailability).not.toHaveBeenCalled()

    await chooseDay(user, 'Thứ Hai')
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))

    expect(await screen.findByText('Thứ phải từ 1 (thứ Hai) đến 7 (Chủ nhật).')).toBeInTheDocument()
  })

  it('TC-F9.1.1-03d: khung chồng lên khung đã có thì hiện đúng câu 422 của API và giữ nguyên dữ liệu đã nhập', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      createAvailability: vi
        .fn()
        .mockRejectedValueOnce(axiosProblem(422, 'Khung giờ bị trùng với khung rảnh đã khai báo.')),
    })
    render(<TrainerAvailabilityPage api={api} />)
    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })

    await chooseDay(user, 'Thứ Ba')
    setTime('Giờ bắt đầu', '11:00')
    setTime('Giờ kết thúc', '14:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))

    expect(
      await screen.findByText('Khung giờ bị trùng với khung rảnh đã khai báo.'),
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('11:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('14:00')
    expect(api.getSchedule).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.1.1-06c: bấm Sửa điền sẵn khung, lưu gửi PUT đúng mã khung và giờ mới; lỗi 403 hiện đúng câu', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      updateAvailability: vi
        .fn()
        .mockRejectedValueOnce(
          axiosProblem(403, 'Bạn không có quyền sửa khung giờ rảnh của huấn luyện viên khác.'),
        )
        .mockResolvedValueOnce(slot({ endTime: '13:00:00' })),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('08:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('12:00')

    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))
    expect(
      await screen.findByText('Bạn không có quyền sửa khung giờ rảnh của huấn luyện viên khác.'),
    ).toBeInTheDocument()

    await user.click(await screen.findByRole('button', { name: /Lưu thay đổi/ }))
    await waitFor(() =>
      expect(api.updateAvailability).toHaveBeenLastCalledWith(10, {
        dayOfWeek: 2,
        startTime: '08:00:00',
        endTime: '13:00',
      }),
    )
    expect(await screen.findByText('Đã cập nhật khung giờ rảnh.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Thêm khung rảnh/ })).toBeInTheDocument()
  })

  it('TC-F9.1.1-07f: xóa khung đang có hội viên đặt thì hiện đúng câu 422 và khung vẫn còn', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      deleteAvailability: vi
        .fn()
        .mockRejectedValueOnce(
          axiosProblem(422, 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
        ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(
      await screen.findByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).toBeInTheDocument()
    expect(api.deleteAvailability).toHaveBeenCalledWith(10)
    expect(screen.getByText('08:00–12:00')).toBeInTheDocument()
  })

  it('TC-F9.1.1-08b: xóa khung không còn buổi đã đặt thì gọi DELETE, báo thành công và tải lại danh sách', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot()]))
        .mockResolvedValueOnce(schedule([])),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(await screen.findByText('Đã xóa khung giờ rảnh.')).toBeInTheDocument()
    expect(await screen.findByText('Chưa khai báo khung giờ rảnh nào')).toBeInTheDocument()
    expect(api.deleteAvailability).toHaveBeenCalledWith(10)
  })

  it('TC-F9.1.1-11c: người không phải PT mở trang thì hiện đúng câu 403, có nút thử lại', async () => {
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockRejectedValue(axiosProblem(403, 'Bạn không có quyền thực hiện thao tác này.')),
    })
    render(<TrainerAvailabilityPage api={api} />)

    expect(
      await screen.findByText('Bạn không có quyền thực hiện thao tác này.'),
    ).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Thử lại' })).toBeInTheDocument()
  })

  it('TC-F9.1.1-06d: đang lưu khung thì không mở sửa khung khác, để form không bị xóa khi lưu xong', async () => {
    const user = userEvent.setup()
    let finish = () => {}
    const api = makeGateway({
      getSchedule: vi.fn(async () => schedule([slot(), slot({ id: 12, dayOfWeek: 4 })])),
      updateAvailability: vi.fn<TrainerAvailabilityGateway['updateAvailability']>(
        (id, input) =>
          new Promise((resolve) => {
            finish = () => resolve(slot({ id, ...input }))
          }),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))

    expect(screen.getByRole('button', { name: 'Sửa khung Thứ Năm 08:00–12:00' })).toBeDisabled()
    await act(async () => finish())
    expect(await screen.findByText('Đã cập nhật khung giờ rảnh.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sửa khung Thứ Năm 08:00–12:00' })).toBeEnabled()
  })

  it('TC-F9.1.1-08c: đang xóa khung thì không mở sửa khung đó, để form không giữ khung đã xóa', async () => {
    const user = userEvent.setup()
    let finish = () => {}
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot()]))
        .mockResolvedValueOnce(schedule([])),
      deleteAvailability: vi.fn(
        () =>
          new Promise<void>((resolve) => {
            finish = () => resolve()
          }),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(screen.getByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' })).toBeDisabled()
    await act(async () => finish())
    expect(await screen.findByText('Đã xóa khung giờ rảnh.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Thêm khung rảnh/ })).toBeInTheDocument()
  })

  it('TC-F9.1.1-08d: đang xóa khung mà form sửa khung đó còn mở thì không gửi yêu cầu cập nhật', async () => {
    const user = userEvent.setup()
    let finish = () => {}
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot()]))
        .mockResolvedValueOnce(schedule([])),
      deleteAvailability: vi.fn(
        () =>
          new Promise<void>((resolve) => {
            finish = () => resolve()
          }),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    const save = screen.getByRole('button', { name: /Lưu thay đổi/ })
    expect(save).toBeDisabled()
    fireEvent.submit(save.closest('form') as HTMLFormElement)
    await act(async () => finish())

    expect(await screen.findByText('Đã xóa khung giờ rảnh.')).toBeInTheDocument()
    expect(api.updateAvailability).not.toHaveBeenCalled()
    expect(api.deleteAvailability).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: /Thêm khung rảnh/ })).toBeInTheDocument()
  })

  it('TC-F9.1.1-06e: đang lưu khung thì không xóa được khung đó', async () => {
    const user = userEvent.setup()
    let finish = () => {}
    const api = makeGateway({
      updateAvailability: vi.fn<TrainerAvailabilityGateway['updateAvailability']>(
        (id, input) =>
          new Promise((resolve) => {
            finish = () => resolve(slot({ id, ...input }))
          }),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))

    const remove = screen.getByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' })
    expect(remove).toBeDisabled()
    await user.click(remove)
    expect(screen.queryByRole('button', { name: 'Đồng ý xóa' })).not.toBeInTheDocument()
    await act(async () => finish())

    expect(await screen.findByText('Đã cập nhật khung giờ rảnh.')).toBeInTheDocument()
    expect(api.deleteAvailability).not.toHaveBeenCalled()
  })

  it('TC-F9.1.1-06f: sửa một giờ của khung có phần giây thì giờ không sửa được gửi lại đúng giá trị API đã trả', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi.fn(async () => schedule([slot({ startTime: '08:00:30' })])),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))

    await waitFor(() =>
      expect(api.updateAvailability).toHaveBeenCalledWith(10, {
        dayOfWeek: 2,
        startTime: '08:00:30',
        endTime: '13:00',
      }),
    )
  })

  it('TC-F9.1.1-06g: khung có hai giờ chỉ lệch nhau phần giây, chỉ đổi thứ thì vẫn lưu được và giữ nguyên hai giờ', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi.fn(async () =>
        schedule([slot({ startTime: '08:00:30', endTime: '08:00:45' })]),
      ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–08:00' }))
    await chooseDay(user, 'Thứ Tư')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))

    await waitFor(() =>
      expect(api.updateAvailability).toHaveBeenCalledWith(10, {
        dayOfWeek: 3,
        startTime: '08:00:30',
        endTime: '08:00:45',
      }),
    )
    expect(screen.queryByText('Giờ kết thúc phải sau giờ bắt đầu.')).not.toBeInTheDocument()
  })

  it('TC-F9.1.1-06h: đang lưu khung mà chuyển màn rồi quay lại thì vẫn khóa, không gửi thêm yêu cầu; lưu xong thì báo kết quả và hiện danh sách mới', async () => {
    const user = userEvent.setup()
    const update = deferred<TrainerAvailability>()
    let endTime = '12:00:00'
    const api = makeGateway({
      getSchedule: vi.fn(async () => schedule([slot({ endTime })])),
      updateAvailability: vi.fn(() => update.promise),
    })
    renderTrainerPages(api)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))
    await leaveAndReturn(user)

    expect(
      await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }),
    ).toBeDisabled()
    const remove = screen.getByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' })
    expect(remove).toBeDisabled()
    await user.click(remove)
    expect(screen.queryByRole('button', { name: 'Đồng ý xóa' })).not.toBeInTheDocument()
    // Form của màn vừa mở lại vẫn là form đang lưu: đúng khung đang sửa, đúng giờ đã nhập, và đang khóa.
    expect(screen.getByText('Sửa khung rảnh')).toBeInTheDocument()
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('08:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('13:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toBeDisabled()
    fireEvent.submit(slotForm())

    endTime = '13:00:00'
    await act(async () => update.resolve(slot({ endTime })))

    expect(await screen.findByText('Đã cập nhật khung giờ rảnh.')).toBeInTheDocument()
    expect(
      await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–13:00' }),
    ).toBeEnabled()
    expect(screen.getByRole('button', { name: /Thêm khung rảnh/ })).toBeEnabled()
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('')
    expect(api.updateAvailability).toHaveBeenCalledTimes(1)
    expect(api.createAvailability).not.toHaveBeenCalled()
    expect(api.deleteAvailability).not.toHaveBeenCalled()
  })

  it('TC-F9.1.1-07g: đang xóa khung mà chuyển màn rồi quay lại thì không xóa hay sửa lần nữa; API từ chối (422) thì màn vừa mở vẫn hiện đúng câu', async () => {
    const user = userEvent.setup()
    const remove = deferred<void>()
    const api = makeGateway({ deleteAvailability: vi.fn(() => remove.promise) })
    renderTrainerPages(api)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))
    await leaveAndReturn(user)

    expect(
      await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }),
    ).toBeDisabled()
    await user.click(screen.getByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    expect(screen.queryByRole('button', { name: 'Đồng ý xóa' })).not.toBeInTheDocument()

    await act(async () =>
      remove.reject(axiosProblem(422, 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.')),
    )

    expect(
      await screen.findByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' })).toBeEnabled()
    expect(api.deleteAvailability).toHaveBeenCalledTimes(1)
    expect(api.updateAvailability).not.toHaveBeenCalled()
  })

  it('TC-F9.1.1-01d: đang thêm khung mà chuyển màn rồi quay lại thì form vẫn khóa, không gửi được yêu cầu thêm thứ hai', async () => {
    const user = userEvent.setup()
    const create = deferred<TrainerAvailability>()
    let created = false
    const added = slot({ id: 11, dayOfWeek: 3, startTime: '14:00:00', endTime: '16:00:00' })
    const api = makeGateway({
      getSchedule: vi.fn(async () => schedule(created ? [slot(), added] : [slot()])),
      createAvailability: vi.fn(() => create.promise),
    })
    renderTrainerPages(api)
    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })

    await chooseDay(user, 'Thứ Tư')
    setTime('Giờ bắt đầu', '14:00')
    setTime('Giờ kết thúc', '16:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))
    await leaveAndReturn(user)

    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })
    expect(screen.getByRole('combobox', { name: 'Thứ' })).toBeDisabled()
    expect(screen.getByLabelText('Giờ bắt đầu')).toBeDisabled()
    expect(screen.getByLabelText('Giờ kết thúc')).toBeDisabled()
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))
    fireEvent.submit(slotForm())

    created = true
    await act(async () => create.resolve(added))

    expect(await screen.findByText('Đã thêm khung giờ rảnh.')).toBeInTheDocument()
    expect(await screen.findByRole('list', { name: 'Khung rảnh Thứ Tư' })).toBeInTheDocument()
    expect(api.createAvailability).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.1.1-09e: khung rảnh lưu xong lúc đang xem Lịch dạy thì Lịch dạy tải lại và hiện khung mới', async () => {
    const user = userEvent.setup()
    const update = deferred<TrainerAvailability>()
    let endTime = '12:00:00'
    const getSchedule = vi.fn(async () => schedule([slot({ endTime })]))
    const api = makeGateway({ getSchedule, updateAvailability: vi.fn(() => update.promise) })
    const scheduleApi: TrainerScheduleGateway = {
      getSchedule: vi.fn(async () => schedule([slot({ endTime })])),
      confirmPtSession: vi.fn(),
      markPtSessionNoShow: vi.fn(),
    }
    renderTrainerPages(api, scheduleApi)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))
    await openSchedulePage(user)
    expect(await screen.findByText('08:00–12:00')).toBeInTheDocument()

    endTime = '13:00:00'
    await act(async () => update.resolve(slot({ endTime })))

    expect(await screen.findByText('08:00–13:00')).toBeInTheDocument()
    expect(scheduleApi.getSchedule).toHaveBeenCalledTimes(2)
  })

  it('TC-F9.1.1-08e: xóa khung đã không còn trên máy chủ (404) thì hiện đúng câu API và tải lại danh sách', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot()]))
        .mockResolvedValueOnce(schedule([])),
      deleteAvailability: vi
        .fn()
        .mockRejectedValueOnce(axiosProblem(404, 'Khung giờ rảnh không tồn tại.')),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(await screen.findByText('Khung giờ rảnh không tồn tại.')).toBeInTheDocument()
    expect(await screen.findByText('Chưa khai báo khung giờ rảnh nào')).toBeInTheDocument()
    expect(api.getSchedule).toHaveBeenCalledTimes(2)
  })

  it('TC-F9.1.1-08f: xóa xong mà danh sách mới chưa về thì khung vừa xóa không còn nút Sửa hay Xóa để gửi thêm yêu cầu', async () => {
    const user = userEvent.setup()
    const reload = deferred<TrainerScheduleResponse>()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot(), slot({ id: 12, dayOfWeek: 4 })]))
        .mockReturnValueOnce(reload.promise),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(await screen.findByText('Đã xóa khung giờ rảnh.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /^(Sửa|Xóa) khung/ })).not.toBeInTheDocument()
    expect(api.getSchedule).toHaveBeenCalledTimes(2)

    await act(async () => reload.resolve(schedule([slot({ id: 12, dayOfWeek: 4 })])))
    expect(
      await screen.findByRole('button', { name: 'Sửa khung Thứ Năm 08:00–12:00' }),
    ).toBeEnabled()
    expect(screen.queryByRole('list', { name: 'Khung rảnh Thứ Ba' })).not.toBeInTheDocument()
    expect(api.deleteAvailability).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.1.1-06i: lưu khung bị API từ chối (422) lúc đang ở màn khác thì quay lại form còn đúng khung và giờ đã nhập kèm đúng câu lỗi; sửa rồi lưu lại gửi PUT cho đúng khung đó', async () => {
    const user = userEvent.setup()
    const firstTry = deferred<TrainerAvailability>()
    const api = makeGateway({
      getSchedule: vi.fn(async () => schedule([slot({ startTime: '08:00:30' })])),
      updateAvailability: vi
        .fn()
        .mockReturnValueOnce(firstTry.promise)
        .mockResolvedValueOnce(slot({ startTime: '08:00:30', endTime: '11:00:00' })),
    })
    renderTrainerPages(api)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '13:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))
    await openSchedulePage(user)
    await act(async () =>
      firstTry.reject(
        axiosProblem(422, 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
      ),
    )
    await user.click(screen.getByRole('link', { name: 'Lịch rảnh' }))

    expect(
      await screen.findByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).toBeInTheDocument()
    expect(screen.getByText('Sửa khung rảnh')).toBeInTheDocument()
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('08:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('13:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toBeEnabled()
    // 422 là từ chối trước khi ghi nên danh sách vẫn đúng, và khung vẫn thao tác được.
    expect(
      await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }),
    ).toBeEnabled()

    setTime('Giờ kết thúc', '11:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))

    expect(await screen.findByText('Đã cập nhật khung giờ rảnh.')).toBeInTheDocument()
    expect(api.updateAvailability).toHaveBeenCalledTimes(2)
    expect(api.updateAvailability).toHaveBeenLastCalledWith(10, {
      dayOfWeek: 2,
      startTime: '08:00:30',
      endTime: '11:00',
    })
    expect(api.createAvailability).not.toHaveBeenCalled()
    expect(
      screen.queryByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Thêm khung rảnh/ })).toBeEnabled()
  })

  it('TC-F9.1.1-03e: đang thêm khung mà chuyển màn rồi quay lại, API báo trùng khung (422) thì form còn nguyên dữ liệu đã nhập kèm đúng câu lỗi; sửa giờ rồi thêm lại được', async () => {
    const user = userEvent.setup()
    const firstTry = deferred<TrainerAvailability>()
    const api = makeGateway({
      createAvailability: vi
        .fn()
        .mockReturnValueOnce(firstTry.promise)
        .mockResolvedValueOnce(slot({ id: 11, startTime: '13:00:00', endTime: '15:00:00' })),
    })
    renderTrainerPages(api)
    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })

    await chooseDay(user, 'Thứ Ba')
    setTime('Giờ bắt đầu', '11:00')
    setTime('Giờ kết thúc', '14:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))
    await leaveAndReturn(user)

    await screen.findByRole('list', { name: 'Khung rảnh Thứ Ba' })
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('11:00')
    expect(screen.getByLabelText('Giờ bắt đầu')).toBeDisabled()

    await act(async () =>
      firstTry.reject(axiosProblem(422, 'Khung giờ bị trùng với khung rảnh đã khai báo.')),
    )

    expect(
      await screen.findByText('Khung giờ bị trùng với khung rảnh đã khai báo.'),
    ).toBeInTheDocument()
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('11:00')
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('14:00')
    expect(screen.getByLabelText('Giờ bắt đầu')).toBeEnabled()

    setTime('Giờ bắt đầu', '13:00')
    setTime('Giờ kết thúc', '15:00')
    await user.click(screen.getByRole('button', { name: /Thêm khung rảnh/ }))

    expect(await screen.findByText('Đã thêm khung giờ rảnh.')).toBeInTheDocument()
    expect(api.createAvailability).toHaveBeenCalledTimes(2)
    expect(api.createAvailability).toHaveBeenLastCalledWith({
      dayOfWeek: 2,
      startTime: '13:00',
      endTime: '15:00',
    })
    expect(screen.getByLabelText('Giờ bắt đầu')).toHaveValue('')
    expect(
      screen.queryByText('Khung giờ bị trùng với khung rảnh đã khai báo.'),
    ).not.toBeInTheDocument()
  })

  it('TC-F9.1.1-08g: lưu khung bị từ chối rồi xóa chính khung đó thì form sửa và câu lỗi cũ không còn', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      getSchedule: vi
        .fn()
        .mockResolvedValueOnce(schedule([slot()]))
        .mockResolvedValue(schedule([])),
      updateAvailability: vi
        .fn()
        .mockRejectedValueOnce(
          axiosProblem(422, 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
        ),
    })
    render(<TrainerAvailabilityPage api={api} />)

    await user.click(await screen.findByRole('button', { name: 'Sửa khung Thứ Ba 08:00–12:00' }))
    setTime('Giờ kết thúc', '09:00')
    await user.click(screen.getByRole('button', { name: /Lưu thay đổi/ }))
    expect(
      await screen.findByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Xóa khung Thứ Ba 08:00–12:00' }))
    await user.click(await screen.findByRole('button', { name: 'Đồng ý xóa' }))

    expect(await screen.findByText('Đã xóa khung giờ rảnh.')).toBeInTheDocument()
    expect(await screen.findByText('Chưa khai báo khung giờ rảnh nào')).toBeInTheDocument()
    expect(screen.queryByText('Sửa khung rảnh')).not.toBeInTheDocument()
    expect(
      screen.queryByText('Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'),
    ).not.toBeInTheDocument()
    expect(screen.getByLabelText('Giờ kết thúc')).toHaveValue('')
    expect(api.updateAvailability).toHaveBeenCalledTimes(1)
  })
})
