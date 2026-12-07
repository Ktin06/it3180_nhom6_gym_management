import { AxiosError, AxiosHeaders } from 'axios'
import { describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../auth/session-store'
import {
  availabilityActionsFor,
  availabilityBusy,
  onTrainerDataChanged,
  ptSessionActionsFor,
  type AvailabilityDraft,
} from './trainer-actions'
import type {
  PtSessionCompletion,
  PtSessionScheduleItem,
  TrainerAvailability,
  TrainerAvailabilityGateway,
  TrainerScheduleGateway,
} from './types/trainer'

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

const SESSION: PtSessionScheduleItem = {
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
}

const DONE: PtSessionCompletion = { id: 1, memberId: 5, status: 'DONE', remainingSessions: 4 }

function scheduleGateway(overrides: Partial<TrainerScheduleGateway> = {}): TrainerScheduleGateway {
  return {
    getSchedule: vi.fn(),
    confirmPtSession: vi.fn(async () => DONE),
    markPtSessionNoShow: vi.fn(async () => ({ ...DONE, status: 'NO_SHOW' as const })),
    ...overrides,
  }
}

const SLOT: TrainerAvailability = {
  id: 10,
  trainerId: 3,
  branchId: 1,
  dayOfWeek: 2,
  startTime: '08:00:00',
  endTime: '12:00:00',
  createdAt: '2026-11-20T01:00:00Z',
  updatedAt: '2026-11-20T01:00:00Z',
}

const DRAFT: AvailabilityDraft = {
  editing: SLOT,
  dayOfWeek: 2,
  startTime: '08:00',
  endTime: '13:00',
}

const INPUT = { dayOfWeek: 2, startTime: '08:00:00', endTime: '13:00' }

function availabilityGateway(
  overrides: Partial<TrainerAvailabilityGateway> = {},
): TrainerAvailabilityGateway {
  return {
    getSchedule: vi.fn(),
    createAvailability: vi.fn(async () => SLOT),
    updateAvailability: vi.fn(async () => SLOT),
    deleteAvailability: vi.fn(async () => undefined),
    ...overrides,
  }
}

describe('sổ thao tác xác nhận buổi PT', () => {
  it('hai lần gọi liền nhau cho cùng một buổi chỉ gửi một yêu cầu', async () => {
    const confirm = deferred<PtSessionCompletion>()
    const api = scheduleGateway({ confirmPtSession: vi.fn(() => confirm.promise) })
    const actions = ptSessionActionsFor(api)

    const first = actions.complete(SESSION, 'DONE')
    const second = actions.complete(SESSION, 'NO_SHOW')

    expect(actions.getSnapshot().pending.has(SESSION.id)).toBe(true)
    confirm.resolve(DONE)
    await Promise.all([first, second])
    expect(api.confirmPtSession).toHaveBeenCalledTimes(1)
    expect(api.markPtSessionNoShow).not.toHaveBeenCalled()
    expect(actions.getSnapshot().pending.size).toBe(0)
  })

  it('cùng gateway trong một phiên đăng nhập thì dùng chung một sổ; đăng nhập lại thì bắt đầu sổ mới, không còn thông báo cũ', async () => {
    const api = scheduleGateway()
    const actions = ptSessionActionsFor(api)
    await actions.complete(SESSION, 'DONE')

    expect(ptSessionActionsFor(api)).toBe(actions)
    expect(actions.getSnapshot().notices.map((notice) => notice.text)).toEqual([
      'Đã xác nhận buổi PT với Nguyễn Văn An đã diễn ra.',
    ])

    beginSession()
    const afterLogin = ptSessionActionsFor(api)

    expect(afterLogin).not.toBe(actions)
    expect(afterLogin.getSnapshot()).toMatchObject({ revision: 0, notices: [] })
    expect(afterLogin.getSnapshot().settled.size).toBe(0)
  })

  it('yêu cầu của phiên trước trả về sau khi đăng nhập lại không ghi khóa hay thông báo vào sổ của phiên mới', async () => {
    const confirm = deferred<PtSessionCompletion>()
    const api = scheduleGateway({ confirmPtSession: vi.fn(() => confirm.promise) })
    const pending = ptSessionActionsFor(api).complete(SESSION, 'DONE')

    beginSession()
    const afterLogin = ptSessionActionsFor(api)
    expect(afterLogin.getSnapshot().pending.size).toBe(0)

    confirm.resolve(DONE)
    await pending

    expect(afterLogin.getSnapshot()).toMatchObject({ revision: 0, notices: [] })
    expect(afterLogin.getSnapshot().settled.size).toBe(0)
  })

  it('thành công hay bị từ chối đều báo cho màn nghe buổi PT tải lại, và thôi báo sau khi hủy đăng ký', async () => {
    const api = scheduleGateway({
      confirmPtSession: vi
        .fn()
        .mockResolvedValueOnce(DONE)
        .mockRejectedValue(axiosProblem(409, 'Buổi PT vừa được một thao tác khác cập nhật.')),
    })
    const actions = ptSessionActionsFor(api)
    const onPtSessions = vi.fn()
    const onAvailabilities = vi.fn()
    const stopPtSessions = onTrainerDataChanged(['pt-sessions'], onPtSessions)
    const stopAvailabilities = onTrainerDataChanged(['availabilities'], onAvailabilities)
    try {
      await actions.complete(SESSION, 'DONE')
      await actions.complete(SESSION, 'DONE')
      expect(onPtSessions).toHaveBeenCalledTimes(2)
      expect(actions.getSnapshot().revision).toBe(2)
      expect(actions.getSnapshot().settled.get(SESSION.id)).toEqual({ revision: 2 })

      stopPtSessions()
      await actions.complete(SESSION, 'DONE')
      expect(onPtSessions).toHaveBeenCalledTimes(2)
      expect(onAvailabilities).not.toHaveBeenCalled()
    } finally {
      stopPtSessions()
      stopAvailabilities()
    }
  })
})

describe('sổ thao tác khung rảnh', () => {
  it('đang lưu thì không xóa, đang xóa thì không lưu', async () => {
    const update = deferred<TrainerAvailability>()
    const remove = deferred<void>()
    const api = availabilityGateway({
      updateAvailability: vi.fn(() => update.promise),
      deleteAvailability: vi.fn(() => remove.promise),
    })
    const actions = availabilityActionsFor(api)

    const saving = actions.save(DRAFT, INPUT)
    expect(availabilityBusy(actions.getSnapshot())).toBe(true)
    await expect(actions.remove(SLOT)).resolves.toBe(false)
    expect(api.deleteAvailability).not.toHaveBeenCalled()
    update.resolve(SLOT)
    await saving
    expect(availabilityBusy(actions.getSnapshot())).toBe(false)

    const removing = actions.remove(SLOT)
    await actions.save(DRAFT, INPUT)
    expect(api.updateAvailability).toHaveBeenCalledTimes(1)
    remove.resolve()
    await expect(removing).resolves.toBe(true)
  })

  it('bản lưu bị từ chối còn kèm lỗi của nó cho tới khi bỏ, và bản đang chờ thì không bỏ được', async () => {
    const update = deferred<TrainerAvailability>()
    const api = availabilityGateway({ updateAvailability: vi.fn(() => update.promise) })
    const actions = availabilityActionsFor(api)

    const saving = actions.save(DRAFT, INPUT)
    actions.discardSubmitted()
    actions.reviseSubmitted({ ...DRAFT, endTime: '14:00' })
    expect(actions.getSnapshot().submitted).toEqual({ draft: DRAFT, pending: true })

    update.reject(axiosProblem(422, 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.'))
    await saving
    expect(actions.getSnapshot().submitted).toEqual({
      draft: DRAFT,
      pending: false,
      formError: 'Khung giờ đã có hội viên đặt, không thể xóa hoặc thu hẹp.',
    })

    actions.reviseSubmitted({ ...DRAFT, endTime: '11:00' })
    expect(actions.getSnapshot().submitted?.draft.endTime).toBe('11:00')
    expect(actions.getSnapshot().submitted?.formError).toBeDefined()

    actions.discardSubmitted()
    expect(actions.getSnapshot().submitted).toBeUndefined()
  })

  it('máy chủ từ chối trước khi ghi (400, 403, 422) thì không báo tải lại; lỗi khác thì danh sách có thể đã đổi nên báo tải lại', async () => {
    const api = availabilityGateway({
      updateAvailability: vi
        .fn()
        .mockRejectedValueOnce(axiosProblem(400, 'Dữ liệu không hợp lệ.'))
        .mockRejectedValueOnce(axiosProblem(403, 'Bạn không có quyền sửa khung giờ rảnh này.'))
        .mockRejectedValueOnce(axiosProblem(422, 'Khung giờ bị trùng với khung rảnh đã khai báo.'))
        .mockRejectedValueOnce(axiosProblem(404, 'Khung giờ rảnh không tồn tại.'))
        .mockRejectedValueOnce(new Error('Network Error'))
        .mockResolvedValueOnce(SLOT),
    })
    const actions = availabilityActionsFor(api)
    const onAvailabilities = vi.fn()
    const stop = onTrainerDataChanged(['availabilities'], onAvailabilities)
    try {
      for (let attempt = 0; attempt < 3; attempt += 1) await actions.save(DRAFT, INPUT)
      expect(onAvailabilities).not.toHaveBeenCalled()
      expect(actions.getSnapshot().revision).toBe(0)

      await actions.save(DRAFT, INPUT)
      await actions.save(DRAFT, INPUT)
      expect(onAvailabilities).toHaveBeenCalledTimes(2)
      expect(actions.getSnapshot().revision).toBe(2)
      expect(actions.getSnapshot().submitted?.pending).toBe(false)

      await actions.save(DRAFT, INPUT)
      expect(onAvailabilities).toHaveBeenCalledTimes(3)
      expect(actions.getSnapshot()).toEqual({
        revision: 3,
        success: 'Đã cập nhật khung giờ rảnh.',
      })
    } finally {
      stop()
    }
  })

  it('đăng nhập lại thì bắt đầu sổ mới, không còn bản lưu bị từ chối hay thông báo của phiên trước', async () => {
    const api = availabilityGateway({
      updateAvailability: vi
        .fn()
        .mockRejectedValue(axiosProblem(422, 'Khung giờ bị trùng với khung rảnh đã khai báo.')),
    })
    const actions = availabilityActionsFor(api)
    await actions.save(DRAFT, INPUT)
    expect(availabilityActionsFor(api).getSnapshot().submitted?.draft).toBe(DRAFT)

    beginSession()

    expect(availabilityActionsFor(api)).not.toBe(actions)
    expect(availabilityActionsFor(api).getSnapshot()).toEqual({ revision: 0 })
  })
})
