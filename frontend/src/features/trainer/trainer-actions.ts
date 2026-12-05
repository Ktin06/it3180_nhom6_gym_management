import axios from 'axios'
import { getSessionEpoch } from '../../auth/session-store'
import { trainerApiDetailMessage, trainerApiFieldErrors } from './api/trainer-api'
import type {
  PtSessionScheduleItem,
  TrainerAvailability,
  TrainerAvailabilityGateway,
  TrainerAvailabilityInput,
  TrainerScheduleGateway,
} from './types/trainer'

/**
 * Thao tác ghi của huấn luyện viên (xác nhận buổi PT, lưu và xóa khung rảnh) được theo dõi ở đây, ngoài component.
 * Rời màn rồi quay lại trong lúc yêu cầu còn chờ thì component cũ đã bị gỡ: nếu khóa và kết quả nằm trong component,
 * màn vừa mở không biết gì về yêu cầu đó, gửi được yêu cầu thứ hai và không tải lại khi yêu cầu đầu xong.
 */

export type TrainerDataTopic = 'pt-sessions' | 'availabilities'

const subscriptions = new Set<{ topics: readonly TrainerDataTopic[]; listener: () => void }>()

/** Nghe tin "dữ liệu loại này trên máy chủ vừa đổi, hoặc có thể đã đổi" để màn đang mở tải lại. */
export function onTrainerDataChanged(topics: readonly TrainerDataTopic[], listener: () => void) {
  const subscription = { topics, listener }
  subscriptions.add(subscription)
  return () => {
    subscriptions.delete(subscription)
  }
}

function announce(topic: TrainerDataTopic) {
  for (const subscription of [...subscriptions]) {
    if (subscription.topics.includes(topic)) subscription.listener()
  }
}

function createStore<S>(initial: S) {
  let state = initial
  const listeners = new Set<() => void>()
  return {
    getSnapshot: () => state,
    subscribe(listener: () => void) {
      listeners.add(listener)
      return () => {
        listeners.delete(listener)
      }
    },
    update(change: (state: S) => S) {
      state = change(state)
      for (const listener of [...listeners]) listener()
    },
  }
}

/**
 * Mỗi gateway một sổ theo dõi, và chỉ trong một phiên đăng nhập: người đăng nhập sau trên cùng tab bắt đầu sổ mới,
 * không thấy khóa hay thông báo của phiên trước.
 */
function perSession<A extends object, T>(create: (api: A) => T) {
  const cache = new WeakMap<A, { epoch: number; value: T }>()
  return (api: A): T => {
    const epoch = getSessionEpoch()
    const cached = cache.get(api)
    if (cached?.epoch === epoch) return cached.value
    const value = create(api)
    cache.set(api, { epoch, value })
    return value
  }
}

// ------------------------------------------------------------------ Xác nhận buổi PT, ghi vắng

export type PtSessionOutcome = 'DONE' | 'NO_SHOW'

export interface TrainerNotice {
  key: number
  kind: 'success' | 'error'
  text: string
}

export interface PtSessionActionsSnapshot {
  /** Tăng mỗi khi một yêu cầu xác nhận hoặc ghi vắng kết thúc. Lịch tải trước mốc này chưa phản ánh kết quả đó. */
  revision: number
  /** Buổi đang có yêu cầu chờ phản hồi. */
  pending: ReadonlySet<number>
  /** Kết quả gần nhất của từng buổi kèm mốc `revision` lúc có kết quả; yêu cầu lỗi thì không có `status`. */
  settled: ReadonlyMap<number, { revision: number; status?: PtSessionOutcome }>
  notices: readonly TrainerNotice[]
}

export interface PtSessionActions {
  subscribe(listener: () => void): () => void
  getSnapshot(): PtSessionActionsSnapshot
  /** Gửi xác nhận hoặc ghi vắng; buổi đang có yêu cầu chờ thì bỏ qua, kể cả khi bấm liền hai lần. */
  complete(session: PtSessionScheduleItem, outcome: PtSessionOutcome): Promise<void>
  dismissNotice(key: number): void
  clearNotices(): void
  /** Lịch tải từ mốc `revision` đã lên màn: bỏ các kết quả mà lịch đó đã phản ánh. */
  forgetSettledUpTo(revision: number): void
}

export const ptSessionActionsFor = perSession((api: TrainerScheduleGateway): PtSessionActions => {
  const store = createStore<PtSessionActionsSnapshot>({
    revision: 0,
    pending: new Set(),
    settled: new Map(),
    notices: [],
  })
  let lastNoticeKey = 0

  async function send(session: PtSessionScheduleItem, outcome: PtSessionOutcome) {
    try {
      if (outcome === 'DONE') {
        await api.confirmPtSession(session.id)
        return {
          status: outcome,
          text: `Đã xác nhận buổi PT với ${session.memberName} đã diễn ra.`,
        }
      }
      await api.markPtSessionNoShow(session.id)
      return { status: outcome, text: `Đã ghi ${session.memberName} vắng mặt buổi PT.` }
    } catch (cause) {
      return { status: undefined, text: trainerApiDetailMessage(cause) }
    }
  }

  return {
    subscribe: store.subscribe,
    getSnapshot: store.getSnapshot,

    async complete(session, outcome) {
      if (store.getSnapshot().pending.has(session.id)) return
      store.update((state) => ({
        ...state,
        pending: new Set(state.pending).add(session.id),
        notices: [],
      }))

      const { status, text } = await send(session, outcome)
      const key = ++lastNoticeKey
      store.update((state) => {
        const revision = state.revision + 1
        const pending = new Set(state.pending)
        pending.delete(session.id)
        return {
          revision,
          pending,
          settled: new Map(state.settled).set(session.id, { revision, status }),
          // Thêm vào chứ không thay: hai buổi xong gần nhau thì kết quả của cả hai đều còn trên màn.
          notices: [...state.notices, { key, kind: status ? 'success' : 'error', text }],
        }
      })
      // Thành công hay lỗi (409, 422) thì trạng thái buổi trên máy chủ đều có thể đã khác lịch đang hiện.
      announce('pt-sessions')
    },

    dismissNotice(key) {
      store.update((state) => ({
        ...state,
        notices: state.notices.filter((notice) => notice.key !== key),
      }))
    },

    clearNotices() {
      if (store.getSnapshot().notices.length === 0) return
      store.update((state) => ({ ...state, notices: [] }))
    },

    forgetSettledUpTo(revision) {
      const { settled } = store.getSnapshot()
      if (![...settled.values()].some((result) => result.revision <= revision)) return
      store.update((state) => ({
        ...state,
        settled: new Map([...state.settled].filter(([, result]) => result.revision > revision)),
      }))
    },
  }
})

// ------------------------------------------------------------------ Lưu và xóa khung rảnh

/** Nội dung form khung rảnh: khung đang sửa (rỗng khi thêm mới) và giá trị các ô đúng như người dùng nhập. */
export interface AvailabilityDraft {
  editing: TrainerAvailability | null
  dayOfWeek?: number
  startTime: string
  endTime: string
}

export interface AvailabilityActionsSnapshot {
  /** Tăng khi một thao tác đã đổi, hoặc có thể đã đổi, khung rảnh trên máy chủ. Danh sách tải trước mốc này đã cũ. */
  revision: number
  /**
   * Bản lưu đã gửi: đang chờ phản hồi (`pending`), hoặc vừa bị từ chối và còn kèm lỗi của nó. Lưu xong thì bỏ.
   * Bản này thay cho bản nháp của màn, nên màn mở lại sau đó vẫn hiện đúng form đã gửi cùng kết quả.
   */
  submitted?: {
    draft: AvailabilityDraft
    pending: boolean
    formError?: string
    /** Lỗi 400 theo từng ô do API trả. */
    fieldErrors?: Record<string, string>
  }
  /** Khung đang chờ xóa. */
  deletingId?: number
  success?: string
  listError?: string
}

/** Lưu và xóa không chạy chồng nhau: mỗi lúc chỉ một yêu cầu ghi khung rảnh. */
export function availabilityBusy(state: AvailabilityActionsSnapshot) {
  return state.submitted?.pending === true || state.deletingId !== undefined
}

export interface AvailabilityActions {
  subscribe(listener: () => void): () => void
  getSnapshot(): AvailabilityActionsSnapshot
  /** Gửi bản nháp: thêm khung mới, hoặc sửa khung `draft.editing`. Đang có yêu cầu khác thì không gửi. */
  save(draft: AvailabilityDraft, input: TrainerAvailabilityInput): Promise<void>
  /** Trả `true` khi xóa xong; đang có yêu cầu khác thì không gửi. */
  remove(slot: TrainerAvailability): Promise<boolean>
  /** Người dùng sửa tiếp bản lưu vừa bị từ chối. */
  reviseSubmitted(draft: AvailabilityDraft): void
  /** Bỏ bản lưu vừa bị từ chối cùng lỗi của nó. Bản đang chờ phản hồi thì không bỏ được. */
  discardSubmitted(): void
  dismiss(...messages: ('success' | 'listError')[]): void
}

/** 400, 403, 422 là máy chủ từ chối trước khi ghi: danh sách đang hiện vẫn đúng. Lỗi khác thì không chắc. */
function rejectedBeforeWriting(error: unknown) {
  return axios.isAxiosError(error) && [400, 403, 422].includes(error.response?.status ?? 0)
}

export const availabilityActionsFor = perSession(
  (api: TrainerAvailabilityGateway): AvailabilityActions => {
    const store = createStore<AvailabilityActionsSnapshot>({ revision: 0 })

    /** Ghi kết quả của một yêu cầu; dữ liệu trên máy chủ có thể đã đổi thì báo các màn đang mở tải lại. */
    function settle(
      result: (state: AvailabilityActionsSnapshot) => AvailabilityActionsSnapshot,
      mayHaveChanged: boolean,
    ) {
      store.update((state) => {
        const next = result(state)
        return mayHaveChanged ? { ...next, revision: state.revision + 1 } : next
      })
      if (mayHaveChanged) announce('availabilities')
    }

    return {
      subscribe: store.subscribe,
      getSnapshot: store.getSnapshot,

      async save(draft, input) {
        if (availabilityBusy(store.getSnapshot())) return
        store.update((state) => ({
          revision: state.revision,
          submitted: { draft, pending: true },
        }))
        try {
          if (draft.editing === null) await api.createAvailability(input)
          else await api.updateAvailability(draft.editing.id, input)
          settle(
            (state) => ({
              revision: state.revision,
              success:
                draft.editing === null ? 'Đã thêm khung giờ rảnh.' : 'Đã cập nhật khung giờ rảnh.',
            }),
            true,
          )
        } catch (cause) {
          const fieldErrors = trainerApiFieldErrors(cause)
          const problem =
            Object.keys(fieldErrors).length > 0
              ? { fieldErrors }
              : { formError: trainerApiDetailMessage(cause) }
          settle(
            (state) => ({ ...state, submitted: { draft, pending: false, ...problem } }),
            !rejectedBeforeWriting(cause),
          )
        }
      },

      async remove(slot) {
        if (availabilityBusy(store.getSnapshot())) return false
        store.update((state) => ({
          revision: state.revision,
          submitted: state.submitted,
          deletingId: slot.id,
        }))
        try {
          await api.deleteAvailability(slot.id)
          settle(
            (state) => ({
              revision: state.revision,
              // Bản lưu bị từ chối của chính khung vừa xóa cũng bỏ: form không giữ khung đã xóa.
              submitted:
                state.submitted?.draft.editing?.id === slot.id ? undefined : state.submitted,
              success: 'Đã xóa khung giờ rảnh.',
            }),
            true,
          )
          return true
        } catch (cause) {
          settle(
            (state) => ({
              revision: state.revision,
              submitted: state.submitted,
              listError: trainerApiDetailMessage(cause),
            }),
            !rejectedBeforeWriting(cause),
          )
          return false
        }
      },

      reviseSubmitted(draft) {
        const { submitted } = store.getSnapshot()
        if (!submitted || submitted.pending) return
        store.update((state) => ({ ...state, submitted: { ...submitted, draft } }))
      },

      discardSubmitted() {
        const { submitted } = store.getSnapshot()
        if (!submitted || submitted.pending) return
        store.update((state) => ({ ...state, submitted: undefined }))
      },

      dismiss(...messages) {
        const current = store.getSnapshot()
        if (!messages.some((message) => current[message] !== undefined)) return
        store.update((state) => {
          const next = { ...state }
          for (const message of messages) delete next[message]
          return next
        })
      },
    }
  },
)
