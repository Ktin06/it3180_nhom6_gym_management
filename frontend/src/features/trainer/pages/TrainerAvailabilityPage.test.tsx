import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { describe, expect, it, vi } from 'vitest'
import type {
  TrainerAvailability,
  TrainerAvailabilityGateway,
  TrainerScheduleResponse,
} from '../types/trainer'
import { TrainerAvailabilityPage } from './TrainerAvailabilityPage'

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
        startTime: '08:00',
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
})
