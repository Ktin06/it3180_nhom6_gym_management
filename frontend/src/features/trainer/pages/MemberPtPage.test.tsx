import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../../auth/session-store'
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

const other: MemberPtSession = {
  id: 9,
  trainerName: 'Trần Thị Mới',
  startAt: '2099-01-12T03:00:00Z',
  endAt: '2099-01-12T04:00:00Z',
  status: 'BOOKED',
}

const cancelled = (session: MemberPtSession): MemberPtSession => ({
  ...session,
  status: 'CANCELLED',
})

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

/** Trang PT của hội viên cạnh một trang khác dưới cùng router, để thử ca rời trang rồi quay lại. */
function renderInApp() {
  render(
    <MemoryRouter initialEntries={['/pt']}>
      <nav>
        <Link to="/pt">Tập với PT</Link>
        <Link to="/khac">Trang khác</Link>
      </nav>
      <Routes>
        <Route path="/pt" element={<MemberPtPage />} />
        <Route path="/khac" element={<p>Nội dung trang khác</p>} />
      </Routes>
    </MemoryRouter>,
  )
}

async function leavePageAndReturn(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByRole('link', { name: 'Trang khác' }))
  expect(await screen.findByText('Nội dung trang khác')).toBeVisible()
  await user.click(screen.getByRole('link', { name: 'Tập với PT' }))
}

const sessionRow = (startDate: string) =>
  screen.findByRole('article', { name: new RegExp(startDate) })
const rowOfBooked = () => sessionRow('05/01/2099')
const rowOfOther = () => sessionRow('12/01/2099')
// Nút đang gửi có thêm biểu tượng trong tên, nên tìm theo phần cuối tên; "Hủy buổi" của hộp thoại không khớp.
const cancelButton = (row: HTMLElement) => within(row).getByRole('button', { name: /Hủy$/ })

async function requestCancel(user: ReturnType<typeof userEvent.setup>, row: HTMLElement) {
  await user.click(cancelButton(row))
  await user.click(await within(row).findByRole('button', { name: 'Hủy buổi' }))
}

async function fillBooking(user: ReturnType<typeof userEvent.setup>, date: string, time: string) {
  const form = await screen.findByRole('form', { name: 'Đặt buổi PT' })
  await user.type(within(form).getByLabelText('Ngày tập'), date)
  await user.type(within(form).getByLabelText('Giờ bắt đầu'), time)
  return form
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
  // Mỗi ca là một phiên đăng nhập mới: khóa, form và thông báo của ca trước không theo sang.
  beginSession()
  vi.spyOn(memberPtApi, 'trainers').mockResolvedValue([
    { id: 3, fullName: 'Lê Văn Huấn', specialties: 'Giảm cân' },
  ])
  vi.spyOn(memberPtApi, 'myMemberships').mockResolvedValue([])
  vi.spyOn(memberPtApi, 'branches').mockResolvedValue([])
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

  async function expectBookingError(status: number, detail: string) {
    vi.spyOn(memberPtApi, 'book').mockRejectedValue(problem(status, detail))
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))

    expect(await screen.findByText(detail)).toBeVisible()
  }

  it('TC-F9.2.1-07c: hiện lỗi đặt buổi khi không có gói PT đang hiệu lực', async () => {
    await expectBookingError(422, 'Bạn không có gói PT đang hiệu lực.')
  })

  it('TC-F9.2.1-10g: hiện lỗi đặt buổi khi khung giờ vừa có người khác đặt', async () => {
    await expectBookingError(409, 'Khung giờ này vừa có người khác đặt.')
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

  it('TC-F9.7.1-11b: đang chờ hủy mà chuyển tab rồi quay lại thì buổi vẫn khóa, chỉ một yêu cầu hủy được gửi, hủy xong thì hiện Đã hủy', async () => {
    const pending = deferred<void>()
    const cancel = vi.spyOn(memberPtApi, 'cancel').mockReturnValue(pending.promise)
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockResolvedValueOnce([booked])
      .mockResolvedValue([cancelled(booked)])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    await user.click(screen.getByRole('tab', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))

    const row = await rowOfBooked()
    await user.click(cancelButton(row))
    expect(screen.queryByRole('button', { name: 'Hủy buổi' })).not.toBeInTheDocument()
    expect(cancel).toHaveBeenCalledTimes(1)

    await act(async () => pending.resolve())

    expect(await screen.findByText('Đã hủy buổi PT.')).toBeVisible()
    expect(await within(await rowOfBooked()).findByText('Đã hủy')).toBeVisible()
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.7.1-11c: đang chờ hủy mà rời trang rồi quay lại thì buổi vẫn khóa, chỉ một yêu cầu hủy được gửi, có kết quả thì trang vừa mở hiện đúng', async () => {
    const pending = deferred<void>()
    const cancel = vi.spyOn(memberPtApi, 'cancel').mockReturnValue(pending.promise)
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockResolvedValueOnce([booked])
      .mockResolvedValue([cancelled(booked)])
    const user = userEvent.setup()
    renderInApp()

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    await leavePageAndReturn(user)
    await user.click(await screen.findByRole('tab', { name: 'Buổi của tôi' }))

    const row = await rowOfBooked()
    await user.click(cancelButton(row))
    expect(screen.queryByRole('button', { name: 'Hủy buổi' })).not.toBeInTheDocument()

    await act(async () => pending.reject(problem(422, 'Đã quá hạn hủy buổi tập.')))

    expect(await screen.findByText('Đã quá hạn hủy buổi tập.')).toBeVisible()
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.7.1-08b: hủy xong mà danh sách mới chưa về thì buổi đã hiện Đã hủy và không còn nút Hủy để gửi lần hai', async () => {
    const reload = deferred<MemberPtSession[]>()
    const cancel = vi.spyOn(memberPtApi, 'cancel').mockResolvedValue()
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockReturnValueOnce(reload.promise)
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())

    expect(await screen.findByText('Đã hủy buổi PT.')).toBeVisible()
    const row = await rowOfBooked()
    expect(within(row).getByText('Đã hủy')).toBeVisible()
    expect(within(row).queryByText('Đã đặt')).not.toBeInTheDocument()
    expect(within(row).queryByRole('button', { name: /Hủy$/ })).not.toBeInTheDocument()
    expect(memberPtApi.sessions).toHaveBeenCalledTimes(2)

    await act(async () => reload.resolve([cancelled(booked)]))
    expect(within(await rowOfBooked()).getByText('Đã hủy')).toBeVisible()
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.7.1-11d: hủy bị từ chối (409) mà danh sách mới chưa về thì buổi vẫn khóa, có danh sách mới thì thao tác lại được', async () => {
    const reload = deferred<MemberPtSession[]>()
    const cancel = vi
      .spyOn(memberPtApi, 'cancel')
      .mockRejectedValue(problem(409, 'Buổi PT vừa được một thao tác khác cập nhật.'))
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked])
      .mockReturnValueOnce(reload.promise)
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())

    expect(await screen.findByText('Buổi PT vừa được một thao tác khác cập nhật.')).toBeVisible()
    const row = await rowOfBooked()
    await waitFor(() => expect(cancelButton(row)).toBeDisabled())
    await user.click(cancelButton(row))
    // Hộp thoại vừa xác nhận đóng lại và bấm vào nút đang khóa không mở hộp thoại mới.
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Hủy buổi' })).not.toBeInTheDocument(),
    )

    await act(async () => reload.resolve([booked]))

    await waitFor(() => expect(cancelButton(row)).toBeEnabled())
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.7.1-01e: buổi A hủy xong trong lúc hộp thoại hủy của buổi B đang mở thì danh sách tải lại không đóng hộp thoại của B', async () => {
    const first = deferred<void>()
    const reload = deferred<MemberPtSession[]>()
    const cancel = vi
      .spyOn(memberPtApi, 'cancel')
      .mockImplementation((id) => (id === booked.id ? first.promise : Promise.resolve()))
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked, other])
      .mockReturnValueOnce(reload.promise)
      .mockResolvedValue([cancelled(booked), cancelled(other)])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    const rowB = await rowOfOther()
    await user.click(cancelButton(rowB))
    const confirmB = await within(rowB).findByRole('button', { name: 'Hủy buổi' })

    await act(async () => first.resolve())
    expect(await within(await rowOfBooked()).findByText('Đã hủy')).toBeVisible()
    expect(memberPtApi.sessions).toHaveBeenCalledTimes(2)
    // Vẫn là đúng nút của hộp thoại đã mở từ trước: danh sách tải lại không gỡ dòng của B.
    expect(confirmB).toBeInTheDocument()

    await act(async () => reload.resolve([cancelled(booked), other]))
    expect(confirmB).toBeInTheDocument()
    await user.click(confirmB)

    await waitFor(() => expect(cancel).toHaveBeenLastCalledWith(other.id))
    expect(cancel).toHaveBeenCalledTimes(2)
    expect(await within(await rowOfOther()).findByText('Đã hủy')).toBeVisible()
  })

  it('TC-F9.7.1-12d: tải lại danh sách lỗi sau khi hủy thì vẫn giữ danh sách đang xem và hộp thoại đang mở, bấm Thử lại tải được danh sách mới', async () => {
    const first = deferred<void>()
    const cancel = vi.spyOn(memberPtApi, 'cancel').mockReturnValue(first.promise)
    vi.mocked(memberPtApi.sessions)
      .mockResolvedValueOnce([booked, other])
      .mockRejectedValueOnce(problem(503, 'Hệ thống đang bận, vui lòng thử lại.'))
      .mockResolvedValue([cancelled(booked), other])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    const rowB = await rowOfOther()
    await user.click(cancelButton(rowB))
    const confirmB = await within(rowB).findByRole('button', { name: 'Hủy buổi' })

    await act(async () => first.resolve())

    expect(await screen.findByText('Hệ thống đang bận, vui lòng thử lại.')).toBeVisible()
    expect(within(await rowOfBooked()).getByText('Đã hủy')).toBeVisible()
    // Vẫn là đúng nút của hộp thoại đã mở từ trước: lần tải lại lỗi không gỡ dòng của B.
    expect(confirmB).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))

    await waitFor(() =>
      expect(screen.queryByText('Hệ thống đang bận, vui lòng thử lại.')).not.toBeInTheDocument(),
    )
    expect(memberPtApi.sessions).toHaveBeenCalledTimes(3)
    expect(within(await rowOfBooked()).getByText('Đã hủy')).toBeVisible()
    expect(within(await rowOfOther()).getByText('Đã đặt')).toBeVisible()
    // Bấm Thử lại là bấm ra ngoài hộp thoại nên hộp thoại tự đóng; dòng của B thì vẫn thao tác được như thường.
    await requestCancel(user, await rowOfOther())
    await waitFor(() => expect(cancel).toHaveBeenLastCalledWith(other.id))
  })

  it('TC-F9.7.1-01f: hai buổi cùng đang chờ hủy thì mỗi buổi khóa riêng và hiện đủ kết quả của cả hai', async () => {
    const first = deferred<void>()
    const second = deferred<void>()
    const cancel = vi
      .spyOn(memberPtApi, 'cancel')
      .mockImplementation((id) => (id === booked.id ? first.promise : second.promise))
    vi.mocked(memberPtApi.sessions).mockResolvedValue([booked, other])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    await requestCancel(user, await rowOfOther())
    expect(cancel).toHaveBeenCalledTimes(2)

    await act(async () => first.resolve())
    await act(async () => second.reject(problem(422, 'Đã quá hạn hủy buổi tập.')))

    expect(await screen.findByText('Đã quá hạn hủy buổi tập.')).toBeVisible()
    expect(screen.getByText('Đã hủy buổi PT.')).toBeVisible()
  })

  it('TC-F9.2.1-10h: đang chờ đặt mà chuyển tab rồi quay lại thì form còn đúng huấn luyện viên, ngày, giờ đã gửi và không gửi được yêu cầu đặt thứ hai', async () => {
    const pending = deferred<void>()
    const book = vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await user.click(screen.getByRole('tab', { name: 'Đặt buổi' }))

    const reopened = await screen.findByRole('form', { name: 'Đặt buổi PT' })
    expect(screen.getByTitle('Lê Văn Huấn · Giảm cân')).toBeVisible()
    expect(within(reopened).getByLabelText('Ngày tập')).toHaveValue('2099-01-05')
    expect(within(reopened).getByLabelText('Giờ bắt đầu')).toHaveValue('10:00')
    await user.click(within(reopened).getByRole('button', { name: /Đặt buổi$/ }))
    fireEvent.submit(reopened)
    expect(book).toHaveBeenCalledTimes(1)

    await act(async () => pending.resolve())

    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
    expect(within(reopened).getByLabelText('Giờ bắt đầu')).toHaveValue('')
    expect(book).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.2.1-10i: đặt bị từ chối (409) lúc đang ở tab khác thì tab đang xem hiện đúng câu của API, quay lại Đặt buổi vẫn thấy câu đó cùng dữ liệu đã nhập', async () => {
    const pending = deferred<void>()
    const detail = 'Khung giờ này vừa có người khác đặt.'
    vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await rowOfBooked()
    await act(async () => pending.reject(problem(409, detail)))

    expect(await screen.findByText(detail)).toBeVisible()

    await user.click(screen.getByRole('tab', { name: 'Đặt buổi' }))

    expect(screen.getByText(detail)).toBeVisible()
    const reopened = await screen.findByRole('form', { name: 'Đặt buổi PT' })
    expect(within(reopened).getByLabelText('Ngày tập')).toHaveValue('2099-01-05')
    expect(within(reopened).getByLabelText('Giờ bắt đầu')).toHaveValue('10:00')
    expect(within(reopened).getByRole('button', { name: 'Đặt buổi' })).toBeEnabled()
  })

  it('TC-F9.2.1-10j: đang chờ đặt mà rời trang rồi quay lại thì form vẫn khóa, chỉ một yêu cầu đặt được gửi, đặt xong thì trang vừa mở báo kết quả', async () => {
    const pending = deferred<void>()
    const book = vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const user = userEvent.setup()
    renderInApp()
    await user.click(await screen.findByRole('combobox', { name: 'Huấn luyện viên' }))
    await user.click(await screen.findByTitle('Lê Văn Huấn · Giảm cân'))
    const form = await fillBooking(user, '2099-01-05', '10:00')

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await leavePageAndReturn(user)

    const reopened = await screen.findByRole('form', { name: 'Đặt buổi PT' })
    expect(within(reopened).getByLabelText('Giờ bắt đầu')).toHaveValue('10:00')
    await user.click(within(reopened).getByRole('button', { name: /Đặt buổi$/ }))
    fireEvent.submit(reopened)
    expect(book).toHaveBeenCalledTimes(1)

    await act(async () => pending.resolve())

    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
    expect(book).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.2.1-10k: đang chờ đặt mà đổi sang huấn luyện viên khác rồi chọn lại thì vẫn không gửi được yêu cầu đặt thứ hai', async () => {
    vi.mocked(memberPtApi.trainers).mockResolvedValue([
      { id: 3, fullName: 'Lê Văn Huấn', specialties: 'Giảm cân' },
      { id: 4, fullName: 'Trần Thị Mới', specialties: null },
    ])
    const pending = deferred<void>()
    const book = vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('combobox', { name: 'Huấn luyện viên' }))
    await user.click(await screen.findByTitle('Trần Thị Mới'))
    await user.click(screen.getByRole('combobox', { name: 'Huấn luyện viên' }))
    await user.click(await screen.findByTitle('Lê Văn Huấn · Giảm cân'))
    const again = await fillBooking(user, '2099-01-05', '10:00')
    await user.click(within(again).getByRole('button', { name: /Đặt buổi$/ }))
    fireEvent.submit(again)

    expect(book).toHaveBeenCalledTimes(1)
    await act(async () => pending.resolve())
    expect(await screen.findByText('Đã đặt buổi PT 60 phút.')).toBeVisible()
    expect(book).toHaveBeenCalledTimes(1)
  })

  async function expectOriginalBookingNotice(succeeds: boolean, text: string) {
    vi.mocked(memberPtApi.trainers).mockResolvedValue([
      { id: 3, fullName: 'Lê Văn Huấn', specialties: 'Giảm cân' },
      { id: 4, fullName: 'Trần Thị Mới', specialties: null },
    ])
    const pending = deferred<void>()
    vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('combobox', { name: 'Huấn luyện viên' }))
    await user.click(await screen.findByTitle('Trần Thị Mới'))
    await fillBooking(user, '2099-01-12', '09:00')
    await act(async () => {
      if (succeeds) pending.resolve()
      else pending.reject(problem(409, text))
    })

    const notice = (await screen.findByText(text)).closest<HTMLElement>('[role="alert"]')!
    expect(
      within(notice).getByText('Lượt đặt với HLV Lê Văn Huấn lúc 10:00 ngày 05/01/2099'),
    ).toBeVisible()
  }

  it('TC-F9.2.1-10m: đổi HLV trong khi chờ, lỗi trùng giờ ghi đúng HLV và giờ đã gửi', async () => {
    await expectOriginalBookingNotice(false, 'Khung giờ này vừa được đặt. Vui lòng chọn giờ khác.')
  })

  it('TC-F9.2.1-01j: đổi HLV trong khi chờ, thông báo thành công ghi đúng HLV và giờ đã gửi', async () => {
    await expectOriginalBookingNotice(true, 'Đã đặt buổi PT 60 phút.')
  })

  it('TC-F9.7.1-02f: kết quả hủy của nhiều buổi thì mỗi câu ghi rõ buổi của nó', async () => {
    vi.spyOn(memberPtApi, 'cancel')
      .mockRejectedValueOnce(problem(422, 'Đã quá hạn hủy buổi tập.'))
      .mockResolvedValueOnce()
    vi.mocked(memberPtApi.sessions).mockResolvedValue([booked, other])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    expect(await screen.findByText('Đã quá hạn hủy buổi tập.')).toBeVisible()
    await requestCancel(user, await rowOfOther())

    const noticeOf = async (text: string) =>
      (await screen.findByText(text)).closest<HTMLElement>('[role="alert"]')!
    expect(
      within(await noticeOf('Đã quá hạn hủy buổi tập.')).getByText(
        'Lượt hủy buổi với HLV Lê Văn Huấn lúc 10:00 ngày 05/01/2099',
      ),
    ).toBeVisible()
    expect(
      within(await noticeOf('Đã hủy buổi PT.')).getByText(
        'Lượt hủy buổi với HLV Trần Thị Mới lúc 10:00 ngày 12/01/2099',
      ),
    ).toBeVisible()
  })

  it('TC-F9.7.1-02e: hủy buổi A bị từ chối rồi gửi hủy buổi B thì câu từ chối của A vẫn còn; hủy lại A thì câu cũ của A được thay', async () => {
    const second = deferred<void>()
    const cancel = vi
      .spyOn(memberPtApi, 'cancel')
      .mockRejectedValueOnce(problem(422, 'Đã quá hạn hủy buổi tập.'))
      .mockReturnValueOnce(second.promise)
      .mockRejectedValueOnce(problem(422, 'Buổi PT đã bắt đầu, không hủy được.'))
    vi.mocked(memberPtApi.sessions).mockResolvedValue([booked, other])
    const user = userEvent.setup()
    render(<MemberPtPage />)

    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await requestCancel(user, await rowOfBooked())
    expect(await screen.findByText('Đã quá hạn hủy buổi tập.')).toBeVisible()

    await requestCancel(user, await rowOfOther())
    await waitFor(() => expect(cancel).toHaveBeenLastCalledWith(other.id))
    expect(screen.getByText('Đã quá hạn hủy buổi tập.')).toBeVisible()

    const rowA = await rowOfBooked()
    await waitFor(() => expect(cancelButton(rowA)).toBeEnabled())
    await requestCancel(user, rowA)

    expect(await screen.findByText('Buổi PT đã bắt đầu, không hủy được.')).toBeVisible()
    expect(screen.queryByText('Đã quá hạn hủy buổi tập.')).not.toBeInTheDocument()
    expect(cancel).toHaveBeenCalledTimes(3)
  })

  it('TC-F9.2.1-01i: đặt xong lúc đang xem tab Tiến độ thì tab đó báo kết quả; bấm đóng thì thông báo không hiện lại ở tab khác', async () => {
    const pending = deferred<void>()
    vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    vi.spyOn(memberPtApi, 'progress').mockResolvedValue({
      memberId: 5,
      memberCode: 'HV000005',
      fullName: 'Nguyễn Văn An',
      from: '2026-09-05',
      to: '2026-12-03',
      bodyMetrics: [],
      workoutLogs: [],
    })
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await user.click(screen.getByRole('tab', { name: 'Tiến độ' }))
    expect(await screen.findByText('Chưa có dữ liệu tiến độ')).toBeVisible()
    await act(async () => pending.resolve())

    const notice = (await screen.findByText('Đã đặt buổi PT 60 phút.')).closest('[role="alert"]')
    expect(notice).toBeVisible()
    await user.click(within(notice as HTMLElement).getByRole('button', { name: /close|đóng/i }))

    await waitFor(() =>
      expect(screen.queryByText('Đã đặt buổi PT 60 phút.')).not.toBeInTheDocument(),
    )
    await user.click(screen.getByRole('tab', { name: 'Buổi của tôi' }))
    await rowOfBooked()
    expect(screen.queryByText('Đã đặt buổi PT 60 phút.')).not.toBeInTheDocument()
  })

  it('TC-F9.2.1-11d: bấm Đặt buổi khi chưa nhập giờ thì nhắc nhập, không gửi, và không còn kèm kết quả của lượt đặt trước', async () => {
    const book = vi
      .spyOn(memberPtApi, 'book')
      .mockRejectedValue(problem(409, 'Khung giờ này vừa có người khác đặt.'))
    const { user, form } = await chooseTrainer()

    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    expect(await screen.findByText('Khung giờ này vừa có người khác đặt.')).toBeVisible()

    await user.clear(within(form).getByLabelText('Giờ bắt đầu'))
    // Nút vừa gửi xong còn biểu tượng đang quay trong tên một lúc, nên tìm theo phần cuối tên.
    await user.click(within(form).getByRole('button', { name: /Đặt buổi$/ }))

    expect(await screen.findByText('Chọn ngày và giờ bắt đầu.')).toBeVisible()
    expect(screen.queryByText('Khung giờ này vừa có người khác đặt.')).not.toBeInTheDocument()
    expect(book).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.2.1-10l: đang chờ đặt mà rời trang, quay lại thì danh sách huấn luyện viên tải lỗi: kết quả đặt vẫn hiện trên trang vừa mở', async () => {
    const pending = deferred<void>()
    const book = vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const user = userEvent.setup()
    renderInApp()
    await user.click(await screen.findByRole('combobox', { name: 'Huấn luyện viên' }))
    await user.click(await screen.findByTitle('Lê Văn Huấn · Giảm cân'))
    const form = await fillBooking(user, '2099-01-05', '10:00')
    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))

    vi.mocked(memberPtApi.trainers).mockRejectedValue(
      problem(503, 'Hệ thống đang bận, vui lòng thử lại.'),
    )
    await leavePageAndReturn(user)
    expect(await screen.findByText('Hệ thống đang bận, vui lòng thử lại.')).toBeVisible()
    await act(async () => pending.reject(problem(422, 'Bạn không có gói PT đang hiệu lực.')))

    expect(await screen.findByText('Bạn không có gói PT đang hiệu lực.')).toBeVisible()
    expect(book).toHaveBeenCalledTimes(1)
  })

  it('TC-F9.2.1-02c: giờ rảnh có giây lẻ hiện cả giây, để giờ hiện không sớm hơn giờ máy chủ chấp nhận', async () => {
    vi.spyOn(memberPtApi, 'availabilities').mockResolvedValue([
      { id: 1, dayOfWeek: 1, startTime: '08:00:30', endTime: '12:00:00' },
    ])
    const { form } = await chooseTrainer()

    expect(await screen.findByText('Thứ Hai: 08:00:30–12:00')).toBeVisible()
    expect(within(form).getByLabelText('Ngày tập')).toHaveValue('2099-01-05')
    expect(screen.getByText('Giờ rảnh ngày đã chọn: 08:00:30–12:00.')).toBeVisible()
  })

  it('TC-F9.2.1-11e: nhập năm 5 chữ số vào ngày tập thì báo ngày không hợp lệ, không đoán giờ rảnh theo thứ và không gửi yêu cầu', async () => {
    const book = vi.spyOn(memberPtApi, 'book').mockResolvedValue()
    const { user, form } = await chooseTrainer()

    fireEvent.change(within(form).getByLabelText('Ngày tập'), { target: { value: '10000-01-05' } })
    expect(screen.queryByText(/Giờ rảnh ngày đã chọn/)).not.toBeInTheDocument()
    expect(screen.queryByText(/không có giờ rảnh vào ngày đã chọn/)).not.toBeInTheDocument()
    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))

    expect(await screen.findByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).toBeVisible()
    expect(book).not.toHaveBeenCalled()

    // Sửa lại thành ngày hợp lệ thì đặt được, lời nhắc cũ không còn.
    fireEvent.change(within(form).getByLabelText('Ngày tập'), { target: { value: '2099-01-05' } })
    await user.click(within(form).getByRole('button', { name: 'Đặt buổi' }))
    await waitFor(() => expect(book).toHaveBeenCalledWith(3, '2099-01-05T10:00:00+07:00'))
    expect(screen.queryByText('Nhập ngày hợp lệ, năm gồm 4 chữ số.')).not.toBeInTheDocument()
  })

  it('TC-F9.2.1-15a: gói PT toàn chuỗi hiện ô chọn chi nhánh và chọn CN02 thì tải HLV CN02; gói riêng thì ẩn ô chọn', async () => {
    const user = userEvent.setup()

    // Ca 1: chỉ có gói PT riêng một chi nhánh -> không hiện ô chọn chi nhánh
    vi.spyOn(memberPtApi, 'myMemberships').mockResolvedValue([
      { packageType: 'PT', branchId: 1, status: 'ACTIVE' },
    ])
    const localView = render(<MemberPtPage />)
    await screen.findByRole('combobox', { name: 'Huấn luyện viên' })
    expect(screen.queryByRole('combobox', { name: 'Chi nhánh' })).not.toBeInTheDocument()
    localView.unmount()

    // Ca 2: có gói PT toàn chuỗi ACTIVE -> hiện ô chọn chi nhánh và chọn CN02 tải HLV CN02
    vi.spyOn(memberPtApi, 'myMemberships').mockResolvedValue([
      { packageType: 'PT', branchId: null, status: 'ACTIVE' },
    ])
    vi.spyOn(memberPtApi, 'branches').mockResolvedValue([
      { id: 1, name: 'Chi nhánh Bách Khoa' },
      { id: 2, name: 'Chi nhánh Cầu Giấy' },
    ])
    const trainersSpy = vi
      .spyOn(memberPtApi, 'trainers')
      .mockResolvedValueOnce([{ id: 3, fullName: 'Lê Văn Huấn', specialties: 'Giảm cân' }])
      .mockResolvedValueOnce([{ id: 9, fullName: 'Nguyễn Minh CN02', specialties: 'Tăng cơ' }])

    render(<MemberPtPage />)
    const branchSelect = await screen.findByRole('combobox', { name: 'Chi nhánh' })
    await user.click(branchSelect)
    await user.click(await screen.findByTitle('Chi nhánh Cầu Giấy'))

    await waitFor(() => expect(trainersSpy).toHaveBeenLastCalledWith(2))
    await user.click(await screen.findByRole('combobox', { name: 'Huấn luyện viên' }))
    expect(await screen.findByTitle('Nguyễn Minh CN02 · Tăng cơ')).toBeInTheDocument()
  })
})
