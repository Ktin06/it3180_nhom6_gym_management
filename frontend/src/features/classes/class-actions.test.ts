import { AxiosError, AxiosHeaders } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../auth/session-store'
import { classActionsFor, rowState, type ClassJob } from './class-actions'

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

const job = (row: ClassJob['row'], overrides: Partial<ClassJob> = {}): ClassJob => ({
  row,
  what: 'capacity',
  title: `Lượt sửa sức chứa dòng ${row}`,
  action: async () => {},
  success: `Đã lưu dòng ${row}.`,
  ...overrides,
})

const sessions = () => classActionsFor('sessions')
const texts = () =>
  sessions()
    .getSnapshot()
    .notices.map((notice) => notice.text)

beforeEach(() => {
  beginSession()
})

describe('sổ thao tác của màn quản lý lớp', () => {
  it('mỗi lúc một thao tác ghi: thao tác thứ hai bị bỏ qua, kể cả ở dòng khác, cho tới khi thao tác đầu có kết quả', async () => {
    const first = deferred<void>()
    const second = vi.fn(async () => {})
    const actions = sessions()

    const running = actions.run(job(30, { action: () => first.promise }))
    await expect(actions.run(job(30, { action: second }))).resolves.toBe(false)
    await expect(actions.run(job(31, { action: second }))).resolves.toBe(false)

    expect(actions.getSnapshot().pending).toEqual({ row: 30, what: 'capacity' })
    first.resolve()
    await expect(running).resolves.toBe(true)
    expect(second).not.toHaveBeenCalled()
    expect(actions.getSnapshot().pending).toBeUndefined()

    await expect(actions.run(job(31, { action: second }))).resolves.toBe(true)
    expect(second).toHaveBeenCalledTimes(1)
  })

  it('mỗi kết quả đều tăng mốc và ghi vào dòng; thành công thì kèm trạng thái mới, bị từ chối thì không', async () => {
    const actions = sessions()

    await actions.run(job(30, { what: 'cancel', becomes: 'CANCELLED' }))
    await expect(
      actions.run(
        job(31, {
          becomes: 'CANCELLED',
          action: () => Promise.reject(axiosProblem(409, 'Trùng lịch phòng.')),
        }),
      ),
    ).resolves.toBe(false)

    const ledger = actions.getSnapshot()
    expect(ledger.revision).toBe(2)
    expect(ledger.settled.get(30)).toEqual({ revision: 1, status: 'CANCELLED' })
    expect(ledger.settled.get(31)).toEqual({ revision: 2, status: undefined })
    // Danh sách tải trước mốc của kết quả thì dòng bị khóa; danh sách tải từ mốc đó trở đi thì hết khóa.
    expect(rowState(ledger, 30, 0)).toEqual({
      sending: undefined,
      becomes: 'CANCELLED',
      locked: true,
    })
    expect(rowState(ledger, 30, 1)).toEqual({
      sending: undefined,
      becomes: undefined,
      locked: false,
    })
    expect(rowState(ledger, 31, 1)).toEqual({
      sending: undefined,
      becomes: undefined,
      locked: true,
    })
    expect(rowState(ledger, 32, 0)).toEqual({
      sending: undefined,
      becomes: undefined,
      locked: false,
    })
  })

  it('dòng đang gửi báo đúng việc đang gửi và bị khóa, dòng khác thì không', () => {
    const actions = sessions()
    void actions.run(job(30, { what: 'time', action: () => new Promise(() => {}) }))

    expect(rowState(actions.getSnapshot(), 30, 0)).toEqual({
      sending: 'time',
      becomes: undefined,
      locked: true,
    })
    expect(rowState(actions.getSnapshot(), 31, 0).locked).toBe(false)
  })

  it('điều kiện xét lúc bấm không đạt thì không gửi, chỉ báo câu từ chối và không tăng mốc', async () => {
    const action = vi.fn(async () => {})
    const actions = sessions()

    await expect(
      actions.run(
        job(30, { action, refuse: () => 'Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.' }),
      ),
    ).resolves.toBe(false)

    expect(action).not.toHaveBeenCalled()
    expect(texts()).toEqual(['Chỉ buổi chưa bắt đầu mới có thể thay đổi hoặc hủy.'])
    expect(actions.getSnapshot().revision).toBe(0)
    expect(actions.getSnapshot().pending).toBeUndefined()

    await expect(actions.run(job(30, { action, refuse: () => undefined }))).resolves.toBe(true)
    expect(action).toHaveBeenCalledTimes(1)
  })

  it('việc mới bắt đầu thì bỏ câu báo thành công cũ và câu báo lỗi cũ của chính dòng đó; câu báo lỗi của dòng khác giữ tới khi người dùng đóng', async () => {
    const actions = sessions()
    const rejected = (detail: string) => () => Promise.reject(axiosProblem(422, detail))

    await actions.run(job(30, { action: rejected('Sức chứa vượt sức chứa phòng (20 chỗ).') }))
    await actions.run(job(31))
    expect(texts()).toEqual(['Sức chứa vượt sức chứa phòng (20 chỗ).', 'Đã lưu dòng 31.'])

    await actions.run(
      job(32, { action: rejected('Phòng phải hoạt động và đủ sức chứa cho buổi học.') }),
    )
    expect(texts()).toEqual([
      'Sức chứa vượt sức chứa phòng (20 chỗ).',
      'Phòng phải hoạt động và đủ sức chứa cho buổi học.',
    ])

    await actions.run(job(30))
    expect(texts()).toEqual([
      'Phòng phải hoạt động và đủ sức chứa cho buổi học.',
      'Đã lưu dòng 30.',
    ])

    actions.dismissNotice(actions.getSnapshot().notices[0].key)
    expect(texts()).toEqual(['Đã lưu dòng 30.'])
  })

  it('mỗi nhóm một sổ riêng: thao tác đang chờ ở lịch lặp không chặn buổi học', async () => {
    const saving = deferred<void>()
    const schedules = classActionsFor('schedules')
    const running = schedules.run(job('new', { what: 'save', action: () => saving.promise }))

    await expect(sessions().run(job(30))).resolves.toBe(true)
    expect(schedules.getSnapshot().pending).toEqual({ row: 'new', what: 'save' })
    expect(schedules.getSnapshot().notices).toEqual([])

    saving.resolve()
    await running
    expect(schedules.getSnapshot().notices.map((notice) => notice.text)).toEqual([
      'Đã lưu dòng new.',
    ])
  })

  it('trong một phiên đăng nhập thì dùng chung một sổ; đăng nhập lại thì bắt đầu sổ mới, và yêu cầu của phiên trước không ghi vào sổ mới', async () => {
    const saving = deferred<void>()
    const before = sessions()
    await before.run(job(30))
    const running = before.run(job(31, { action: () => saving.promise }))
    expect(sessions()).toBe(before)

    beginSession()
    const afterLogin = sessions()

    expect(afterLogin).not.toBe(before)
    expect(afterLogin.getSnapshot()).toMatchObject({ revision: 0, notices: [] })
    expect(afterLogin.getSnapshot().pending).toBeUndefined()

    saving.resolve()
    await running
    expect(afterLogin.getSnapshot()).toMatchObject({ revision: 0, notices: [] })
    expect(afterLogin.getSnapshot().pending).toBeUndefined()
    expect(afterLogin.getSnapshot().settled.size).toBe(0)
  })
})
