import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { memberPtApi, type MemberPtSession } from '../api/member-pt-api'
import { MemberPtPage } from './MemberPtPage'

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

const booked: MemberPtSession = {
  id: 8,
  trainerName: 'Lê Văn Huấn',
  startAt: '2099-01-05T03:00:00Z',
  endAt: '2099-01-05T04:00:00Z',
  status: 'BOOKED',
}

async function chooseTrainer() {
  const user = userEvent.setup()
  render(<MemberPtPage />)
  await user.click(await screen.findByRole('combobox', { name: 'Huấn luyện viên' }))
  await user.click(await screen.findByTitle('Lê Văn Huấn · Giảm cân'))
  const form = await screen.findByRole('form', { name: 'Đặt buổi PT' })
  // 05/01/2099 là thứ Hai.
  await user.type(within(form).getByLabelText('Ngày tập'), '2099-01-05')
  await user.type(within(form).getByLabelText('Giờ bắt đầu'), '10:00')
  return { user, form }
}

beforeEach(() => {
  vi.spyOn(memberPtApi, 'trainers').mockResolvedValue([
    { id: 3, fullName: 'Lê Văn Huấn', specialties: 'Giảm cân' },
  ])
  vi.spyOn(memberPtApi, 'availabilities').mockResolvedValue([
    { id: 1, dayOfWeek: 1, startTime: '08:00:00', endTime: '12:00:00' },
  ])
  vi.spyOn(memberPtApi, 'sessions').mockResolvedValue([booked])
})
afterEach(() => vi.restoreAllMocks())

describe('buổi PT của hội viên M-03', () => {
  it('TC-F9.2.1-01e: đặt buổi gửi giờ Việt Nam và báo thành công', async () => {
    const book = vi.spyOn(memberPtApi, 'book').mockResolvedValue()
    const { user, form } = await chooseTrainer()

    expect(screen.getByText('Giờ rảnh ngày đã chọn: 08:00–12:00.')).toBeVisible()
    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))

    await waitFor(() => expect(book).toHaveBeenCalledWith(3, '2099-01-05T10:00:00+07:00'))
    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
  })

  it.each([
    ['TC-F9.2.1-07c', 422, 'Bạn không có gói PT đang hiệu lực.'],
    ['TC-F9.2.1-10g', 409, 'Khung giờ này vừa có người khác đặt.'],
  ])('%s: lỗi đặt buổi hiện nguyên câu của API', async (_code, status, detail) => {
    vi.spyOn(memberPtApi, 'book').mockRejectedValue(problem(status, detail))
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))

    expect(await screen.findByText(detail)).toBeVisible()
  })

  it('TC-F9.2.1-01f: đặt xong sau khi đã chuyển tab thì Buổi của tôi tải lại và hiện buổi mới', async () => {
    let finish = () => {}
    vi.spyOn(memberPtApi, 'book').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    vi.mocked(memberPtApi.sessions).mockResolvedValueOnce([]).mockResolvedValue([booked])
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    expect(await screen.findByText('Bạn chưa đặt buổi PT nào.')).toBeVisible()
    await act(async () => finish())

    expect(await screen.findByText('Lê Văn Huấn')).toBeVisible()
    expect(screen.queryByText('Bạn chưa đặt buổi PT nào.')).not.toBeInTheDocument()
  })

  it('TC-F9.7.1-01b: hủy buổi phải xác nhận rồi tải lại danh sách', async () => {
    const cancel = vi.spyOn(memberPtApi, 'cancel').mockResolvedValue()
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy' }))
    expect(cancel).not.toHaveBeenCalled()
    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))

    await waitFor(() => expect(cancel).toHaveBeenCalledWith(8))
    expect(await screen.findByText('Đã hủy buổi PT.')).toBeVisible()
    expect(memberPtApi.sessions).toHaveBeenCalledTimes(2)
  })

  it('TC-F9.7.1-02d: hủy sát giờ hiện nguyên câu của API', async () => {
    vi.spyOn(memberPtApi, 'cancel').mockRejectedValue(problem(422, 'Đã quá hạn hủy buổi tập.'))
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))

    expect(await screen.findByText('Đã quá hạn hủy buổi tập.')).toBeVisible()
  })

  it('TC-F9.6.1-01b: tab tiến độ đọc tiến độ của chính hội viên', async () => {
    const progress = vi.spyOn(memberPtApi, 'progress').mockResolvedValue({
      memberId: 5,
      memberCode: 'HV000005',
      fullName: 'Nguyễn Văn An',
      from: '2026-09-05',
      to: '2026-12-03',
      bodyMetrics: [],
      workoutLogs: [],
    })
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Tiến độ' }))

    expect(await screen.findByText('Chưa có dữ liệu tiến độ')).toBeVisible()
    expect(progress).toHaveBeenCalledWith({})
  })

  it('TC-F9.7.1-01c: đặt và hủy cùng đang chờ, đặt xong trước thì danh sách vẫn hiện đúng cả hai', async () => {
    let finishBook = () => {}
    let finishCancel = () => {}
    vi.spyOn(memberPtApi, 'book').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finishBook = () => resolve()
        }),
    )
    vi.spyOn(memberPtApi, 'cancel').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finishCancel = () => resolve()
        }),
    )
    const added: MemberPtSession = {
      ...booked,
      id: 9,
      trainerName: 'Trần Thị Mới',
      startAt: '2099-01-12T03:00:00Z',
      endAt: '2099-01-12T04:00:00Z',
    }
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockResolvedValueOnce([booked, added])
      .mockResolvedValue([{ ...booked, status: 'CANCELLED' }, added])
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    await act(async () => finishBook())
    expect(await screen.findByText('Trần Thị Mới')).toBeVisible()
    await act(async () => finishCancel())

    expect(await screen.findByText('Đã hủy')).toBeVisible()
    expect(screen.getByText('Trần Thị Mới')).toBeVisible()
    expect(screen.getByText('Đã hủy buổi PT.')).toBeVisible()
  })

  it('TC-F9.7.1-01d: rời tab rồi quay lại khi đang chờ hủy thì danh sách vẫn cập nhật', async () => {
    let finishCancel = () => {}
    vi.spyOn(memberPtApi, 'cancel').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finishCancel = () => resolve()
        }),
    )
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockResolvedValueOnce([booked])
      .mockResolvedValue([{ ...booked, status: 'CANCELLED' }])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy' }))
    await user.click(await screen.findByRole('button', { name: 'Hủy buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    expect(await screen.findByText('Đã đặt')).toBeVisible()
    await act(async () => finishCancel())

    expect(await screen.findByText('Đã hủy')).toBeVisible()
  })

  it('TC-F9.2.1-01g: đổi giờ khi đang chờ đặt thì đặt xong không xóa giờ vừa nhập', async () => {
    let finish = () => {}
    vi.spyOn(memberPtApi, 'book').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    const time = within(form).getByLabelText('Giờ bắt đầu')
    await user.clear(time)
    await user.type(time, '11:00')
    await act(async () => finish())

    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
    expect(time).toHaveValue('11:00')
  })

  it('TC-F9.2.1-01h: đổi ngày khi đang chờ đặt thì đặt xong vẫn giữ giờ đang nhập', async () => {
    let finish = () => {}
    vi.spyOn(memberPtApi, 'book').mockImplementation(
      () =>
        new Promise<void>((resolve) => {
          finish = () => resolve()
        }),
    )
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    const date = within(form).getByLabelText('Ngày tập')
    await user.clear(date)
    await user.type(date, '2099-01-12')
    await act(async () => finish())

    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
    expect(date).toHaveValue('2099-01-12')
    expect(within(form).getByLabelText('Giờ bắt đầu')).toHaveValue('10:00')
  })
})
