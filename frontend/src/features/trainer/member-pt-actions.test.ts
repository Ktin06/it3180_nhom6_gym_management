import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../auth/session-store'
import { memberPtApi, type MemberPtSession } from './api/member-pt-api'
import { memberPtActions } from './member-pt-actions'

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

const SESSION_A: MemberPtSession = {
  id: 8,
  trainerName: 'Lê Văn Huấn',
  startAt: '2099-01-05T03:00:00Z',
  endAt: '2099-01-05T04:00:00Z',
  status: 'BOOKED',
}
const SESSION_B: MemberPtSession = { ...SESSION_A, id: 9, startAt: '2099-01-12T03:00:00Z' }

function fill(trainerId: number, date: string, time: string) {
  const actions = memberPtActions()
  actions.selectTrainer(trainerId)
  actions.editDraft({ date, time })
  return actions
}

const texts = () =>
  memberPtActions()
    .getSnapshot()
    .notices.map((notice) => notice.text)

beforeEach(() => {
  beginSession()
})
afterEach(() => vi.restoreAllMocks())

describe('sổ thao tác buổi PT của hội viên', () => {
  it('form chưa đủ thì không gửi; hai lần gọi liền nhau chỉ gửi một yêu cầu đặt, kể cả khi đã đổi huấn luyện viên', async () => {
    const pending = deferred<void>()
    const book = vi.spyOn(memberPtApi, 'book').mockReturnValue(pending.promise)
    const actions = memberPtActions()

    actions.selectTrainer(3)
    actions.editDraft({ date: '2099-01-05' })
    await actions.book('Lê Văn Huấn')
    expect(book).not.toHaveBeenCalled()

    actions.editDraft({ time: '10:00' })
    const first = actions.book('Lê Văn Huấn')
    const second = actions.book('Lê Văn Huấn')
    fill(4, '2099-01-06', '09:00')
    const third = actions.book('Lê Văn Huấn')

    expect(actions.getSnapshot().booking).toEqual({
      trainerId: 3,
      date: '2099-01-05',
      time: '10:00',
    })
    pending.resolve()
    await Promise.all([first, second, third])
    expect(book).toHaveBeenCalledTimes(1)
    expect(book).toHaveBeenCalledWith(3, '2099-01-05T10:00:00+07:00')
    expect(actions.getSnapshot().booking).toBeUndefined()
  })

  it('đặt xong chỉ xóa ô giờ khi form còn đúng như lúc gửi; đặt lỗi thì giữ nguyên form', async () => {
    const book = vi.spyOn(memberPtApi, 'book').mockResolvedValue()
    const actions = fill(3, '2099-01-05', '10:00')

    await actions.book('Lê Văn Huấn')
    expect(actions.getSnapshot().draft).toEqual({ trainerId: 3, date: '2099-01-05', time: '' })

    actions.editDraft({ time: '10:00' })
    const sending = actions.book('Lê Văn Huấn')
    actions.editDraft({ time: '11:00' })
    await sending
    expect(actions.getSnapshot().draft).toEqual({ trainerId: 3, date: '2099-01-05', time: '11:00' })

    book.mockRejectedValue(axiosProblem(409, 'Khung giờ này vừa có người khác đặt.'))
    await actions.book('Lê Văn Huấn')
    expect(actions.getSnapshot().draft).toEqual({ trainerId: 3, date: '2099-01-05', time: '11:00' })
    expect(texts()).toEqual(['Khung giờ này vừa có người khác đặt.'])
  })

  it('đổi huấn luyện viên thì bỏ ngày giờ đang nhập; chọn lại đúng người đang chọn thì giữ', () => {
    const actions = fill(3, '2099-01-05', '10:00')

    actions.selectTrainer(3)
    expect(actions.getSnapshot().draft).toEqual({ trainerId: 3, date: '2099-01-05', time: '10:00' })

    actions.selectTrainer(4)
    expect(actions.getSnapshot().draft).toEqual({ trainerId: 4, date: '', time: '' })
  })

  it('hai lần gọi liền nhau cho cùng một buổi chỉ gửi một yêu cầu hủy; buổi khác vẫn hủy được song song', async () => {
    const first = deferred<void>()
    const cancel = vi
      .spyOn(memberPtApi, 'cancel')
      .mockImplementation((id) => (id === SESSION_A.id ? first.promise : Promise.resolve()))
    const actions = memberPtActions()

    const a1 = actions.cancel(SESSION_A)
    const a2 = actions.cancel(SESSION_A)
    await actions.cancel(SESSION_B)

    expect(cancel.mock.calls).toEqual([[SESSION_A.id], [SESSION_B.id]])
    expect([...actions.getSnapshot().cancelling]).toEqual([SESSION_A.id])
    first.resolve()
    await Promise.all([a1, a2])
    expect(actions.getSnapshot().cancelling.size).toBe(0)
  })

  it('mỗi kết quả đặt hoặc hủy đều tăng mốc; kết quả hủy ghi kèm mốc, hủy bị từ chối thì không ghi trạng thái', async () => {
    vi.spyOn(memberPtApi, 'book').mockRejectedValue(
      axiosProblem(422, 'Bạn không có gói PT đang hiệu lực.'),
    )
    vi.spyOn(memberPtApi, 'cancel')
      .mockResolvedValueOnce()
      .mockRejectedValueOnce(axiosProblem(409, 'Buổi PT vừa được một thao tác khác cập nhật.'))
    const actions = fill(3, '2099-01-05', '10:00')

    await actions.book('Lê Văn Huấn')
    expect(actions.getSnapshot().revision).toBe(1)

    await actions.cancel(SESSION_A)
    await actions.cancel(SESSION_B)

    expect(actions.getSnapshot().revision).toBe(3)
    expect(actions.getSnapshot().settled.get(SESSION_A.id)).toEqual({
      revision: 2,
      status: 'CANCELLED',
    })
    expect(actions.getSnapshot().settled.get(SESSION_B.id)).toEqual({
      revision: 3,
      status: undefined,
    })
  })

  it('việc mới bắt đầu thì bỏ câu báo thành công cũ và câu báo lỗi cũ của chính việc đó; câu báo lỗi của việc khác giữ tới khi người dùng đóng', async () => {
    vi.spyOn(memberPtApi, 'book').mockRejectedValue(
      axiosProblem(409, 'Khung giờ này vừa có người khác đặt.'),
    )
    vi.spyOn(memberPtApi, 'cancel')
      .mockRejectedValueOnce(axiosProblem(422, 'Đã quá hạn hủy buổi tập.'))
      .mockResolvedValue()
    const actions = fill(3, '2099-01-05', '10:00')

    await actions.book('Lê Văn Huấn')
    await actions.cancel(SESSION_A)
    await actions.cancel(SESSION_B)
    expect(texts()).toEqual([
      'Khung giờ này vừa có người khác đặt.',
      'Đã quá hạn hủy buổi tập.',
      'Đã hủy buổi PT.',
    ])

    // Hủy lại A: câu lỗi cũ của A và câu thành công của B được bỏ, câu lỗi của lượt đặt vẫn còn.
    await actions.cancel(SESSION_A)
    expect(texts()).toEqual(['Khung giờ này vừa có người khác đặt.', 'Đã hủy buổi PT.'])

    actions.forgetBookingResult()
    expect(texts()).toEqual(['Đã hủy buổi PT.'])

    actions.dismissNotice(actions.getSnapshot().notices[0].key)
    expect(texts()).toEqual([])
  })

  it('hai việc cùng đang chờ thì kết quả của cả hai đều hiện, việc xong sau không xóa kết quả của việc xong trước', async () => {
    const first = deferred<void>()
    const second = deferred<void>()
    vi.spyOn(memberPtApi, 'cancel').mockImplementation((id) =>
      id === SESSION_A.id ? first.promise : second.promise,
    )
    const actions = memberPtActions()
    const pending = [actions.cancel(SESSION_A), actions.cancel(SESSION_B)]

    first.resolve()
    second.reject(axiosProblem(422, 'Đã quá hạn hủy buổi tập.'))
    await Promise.all(pending)

    expect(texts()).toEqual(['Đã hủy buổi PT.', 'Đã quá hạn hủy buổi tập.'])
  })

  it('trong một phiên đăng nhập thì dùng chung một sổ; đăng nhập lại thì bắt đầu sổ mới, không còn form, khóa hay thông báo cũ', async () => {
    vi.spyOn(memberPtApi, 'cancel').mockResolvedValue()
    const actions = fill(3, '2099-01-05', '10:00')
    await actions.cancel(SESSION_A)
    expect(memberPtActions()).toBe(actions)

    beginSession()
    const afterLogin = memberPtActions()

    expect(afterLogin).not.toBe(actions)
    expect(afterLogin.getSnapshot()).toMatchObject({
      revision: 0,
      draft: { date: '', time: '' },
      notices: [],
    })
    expect(afterLogin.getSnapshot().settled.size).toBe(0)
  })

  it('yêu cầu của phiên trước trả về sau khi đăng nhập lại không ghi khóa hay thông báo vào sổ của phiên mới', async () => {
    const cancelling = deferred<void>()
    const booking = deferred<void>()
    vi.spyOn(memberPtApi, 'cancel').mockReturnValue(cancelling.promise)
    vi.spyOn(memberPtApi, 'book').mockReturnValue(booking.promise)
    const before = fill(3, '2099-01-05', '10:00')
    const pending = [before.cancel(SESSION_A), before.book('Lê Văn Huấn')]

    beginSession()
    const afterLogin = memberPtActions()
    expect(afterLogin.getSnapshot().cancelling.size).toBe(0)
    expect(afterLogin.getSnapshot().booking).toBeUndefined()

    cancelling.resolve()
    booking.reject(axiosProblem(409, 'Khung giờ này vừa có người khác đặt.'))
    await Promise.all(pending)

    expect(afterLogin.getSnapshot()).toMatchObject({ revision: 0, notices: [] })
    expect(afterLogin.getSnapshot().settled.size).toBe(0)
  })
})
