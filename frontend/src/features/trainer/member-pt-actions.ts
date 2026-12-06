import { useMemo, useSyncExternalStore } from 'react'
import { getSessionEpoch } from '../../auth/session-store'
import { memberPtApi, type MemberPtSession } from './api/member-pt-api'
import { isIsoDate } from '../../services/time-text'
import { trainerApiDetailMessage } from './api/trainer-api'
import { formatVnDate, formatVnDateFromUtc, formatVnTime } from './trainer-time'

/**
 * Thao tác đặt và hủy buổi PT của hội viên được theo dõi ở đây, ngoài component. Các tab của trang bị gỡ khi chuyển
 * tab, cả trang bị gỡ khi sang trang khác: nếu khóa, kết quả và form đang gửi nằm trong component thì phần vừa mở lại
 * không biết gì về yêu cầu còn chờ, gửi được yêu cầu thứ hai và không hiện kết quả khi yêu cầu đầu xong.
 */

export interface MemberPtNotice {
  key: number
  kind: 'success' | 'error'
  /**
   * Yêu cầu nào: huấn luyện viên và giờ lúc gửi. Kết quả có thể hiện khi form đã chuyển sang huấn luyện viên khác,
   * ở tab khác, hay cạnh kết quả của buổi khác, nên tự nó phải nói rõ.
   */
  title: string
  text: string
  /** Kết quả này của lượt đặt hay của buổi nào (theo id). */
  about: 'booking' | number
}

/** Form đặt buổi: huấn luyện viên đang chọn, ngày và giờ đang nhập. */
export interface MemberPtBookingDraft {
  trainerId?: number
  date: string
  time: string
}

type SentBooking = Required<MemberPtBookingDraft>

export interface MemberPtActionsSnapshot {
  /** Tăng mỗi khi một lượt đặt hoặc hủy có kết quả. Danh sách buổi tải trước mốc này chưa phản ánh kết quả đó. */
  revision: number
  draft: MemberPtBookingDraft
  /** Lượt đặt đang chờ phản hồi. Mỗi lúc chỉ một lượt, dù người dùng đổi huấn luyện viên, đổi tab hay rời trang. */
  booking?: SentBooking
  /** Buổi đang có yêu cầu hủy chờ phản hồi. */
  cancelling: ReadonlySet<number>
  /** Kết quả hủy gần nhất của từng buổi kèm mốc `revision` lúc có kết quả; yêu cầu lỗi thì không có `status`. */
  settled: ReadonlyMap<number, { revision: number; status?: 'CANCELLED' }>
  /**
   * Kết quả đặt và hủy, tab nào của trang cũng hiện. Câu báo lỗi còn đó tới khi người dùng đóng hoặc gửi lại đúng
   * việc đó; câu báo thành công còn tới khi đóng hoặc có thao tác mới.
   */
  notices: readonly MemberPtNotice[]
}

export interface MemberPtActions {
  subscribe(listener: () => void): () => void
  getSnapshot(): MemberPtActionsSnapshot
  /** Đổi huấn luyện viên thì bỏ ngày và giờ đang nhập. */
  selectTrainer(trainerId: number): void
  editDraft(change: Partial<Pick<MemberPtBookingDraft, 'date' | 'time'>>): void
  /**
   * Gửi lượt đặt theo form hiện tại; `trainerName` là tên của huấn luyện viên đang chọn. Form chưa đủ hoặc ngày không
   * hợp lệ, hoặc đang có lượt đặt chờ, thì không gửi.
   */
  book(trainerName: string): Promise<void>
  /** Gửi yêu cầu hủy; buổi đang có yêu cầu hủy chờ thì bỏ qua, kể cả khi bấm liền hai lần. */
  cancel(session: MemberPtSession): Promise<void>
  /** Bỏ kết quả của lượt đặt trước, khi lượt bấm mới chưa gửi được vì form còn thiếu. */
  forgetBookingResult(): void
  dismissNotice(key: number): void
}

const requestTitle = (action: string, trainerName: string, time: string, date: string) =>
  `Lượt ${action} với HLV ${trainerName} lúc ${time} ngày ${date}`

function createMemberPtActions(): MemberPtActions {
  let state: MemberPtActionsSnapshot = {
    revision: 0,
    draft: { date: '', time: '' },
    cancelling: new Set(),
    settled: new Map(),
    notices: [],
  }
  const listeners = new Set<() => void>()
  let lastNoticeKey = 0

  function update(change: (state: MemberPtActionsSnapshot) => MemberPtActionsSnapshot) {
    state = change(state)
    for (const listener of [...listeners]) listener()
  }

  const notice = (
    about: MemberPtNotice['about'],
    title: string,
    kind: MemberPtNotice['kind'],
    text: string,
  ): MemberPtNotice => ({ key: ++lastNoticeKey, kind, title, text, about })

  /**
   * Thông báo còn lại khi một việc mới bắt đầu. Câu báo thành công cũ đã xong vai trò (danh sách đã phản ánh nó);
   * câu báo lỗi của việc khác thì giữ, vì người dùng có thể chưa kịp đọc.
   */
  const carriedOver = (about: MemberPtNotice['about'], notices: readonly MemberPtNotice[]) =>
    notices.filter((item) => item.kind === 'error' && item.about !== about)

  return {
    subscribe(listener) {
      listeners.add(listener)
      return () => {
        listeners.delete(listener)
      }
    },
    getSnapshot: () => state,

    selectTrainer(trainerId) {
      if (state.draft.trainerId === trainerId) return
      update((current) => ({ ...current, draft: { trainerId, date: '', time: '' } }))
    },

    editDraft(change) {
      update((current) => ({ ...current, draft: { ...current.draft, ...change } }))
    },

    async book(trainerName) {
      const { trainerId, date, time } = state.draft
      if (state.booking || trainerId === undefined || !isIsoDate(date) || !time) return
      const sent: SentBooking = { trainerId, date, time }
      update((current) => ({
        ...current,
        booking: sent,
        notices: carriedOver('booking', current.notices),
      }))

      const title = requestTitle('đặt', trainerName, time, formatVnDate(date))
      let result: MemberPtNotice
      try {
        // Giờ nhập là giờ Việt Nam (UTC+7, không đổi mùa).
        await memberPtApi.book(trainerId, `${date}T${time}:00+07:00`)
        result = notice('booking', title, 'success', 'Đã đặt buổi PT 60 phút.')
      } catch (cause) {
        result = notice('booking', title, 'error', trainerApiDetailMessage(cause))
      }
      update((current) => {
        const { draft } = current
        // Đặt xong thì xóa ô giờ để không gửi lại đúng lượt vừa đặt. Người dùng đã đổi huấn luyện viên, ngày hoặc
        // giờ trong lúc chờ thì giữ nguyên những gì họ đang nhập.
        const untouched =
          draft.trainerId === sent.trainerId && draft.date === sent.date && draft.time === sent.time
        return {
          ...current,
          revision: current.revision + 1,
          booking: undefined,
          draft: result.kind === 'success' && untouched ? { ...draft, time: '' } : draft,
          notices: [...current.notices, result],
        }
      })
    },

    async cancel(session) {
      if (state.cancelling.has(session.id)) return
      update((current) => ({
        ...current,
        cancelling: new Set(current.cancelling).add(session.id),
        notices: carriedOver(session.id, current.notices),
      }))

      const title = requestTitle(
        'hủy buổi',
        session.trainerName,
        formatVnTime(session.startAt),
        formatVnDateFromUtc(session.startAt),
      )
      let status: 'CANCELLED' | undefined
      let result: MemberPtNotice
      try {
        await memberPtApi.cancel(session.id)
        status = 'CANCELLED'
        result = notice(session.id, title, 'success', 'Đã hủy buổi PT.')
      } catch (cause) {
        result = notice(session.id, title, 'error', trainerApiDetailMessage(cause))
      }
      update((current) => {
        // Thành công hay bị từ chối thì trạng thái buổi trên máy chủ đều có thể đã khác danh sách đang hiện.
        const revision = current.revision + 1
        const cancelling = new Set(current.cancelling)
        cancelling.delete(session.id)
        return {
          ...current,
          revision,
          cancelling,
          settled: new Map(current.settled).set(session.id, { revision, status }),
          notices: [...current.notices, result],
        }
      })
    },

    forgetBookingResult() {
      if (state.notices.some((item) => item.about === 'booking'))
        update((current) => ({
          ...current,
          notices: current.notices.filter((item) => item.about !== 'booking'),
        }))
    },

    dismissNotice(key) {
      update((current) => ({
        ...current,
        notices: current.notices.filter((item) => item.key !== key),
      }))
    },
  }
}

let current: { epoch: number; actions: MemberPtActions } | undefined

/**
 * Sổ thao tác của phiên đăng nhập hiện tại. Người đăng nhập sau trên cùng tab bắt đầu sổ mới, không thấy khóa, form
 * hay thông báo của phiên trước.
 */
export function memberPtActions(): MemberPtActions {
  const epoch = getSessionEpoch()
  if (current?.epoch !== epoch) current = { epoch, actions: createMemberPtActions() }
  return current.actions
}

/** Sổ thao tác cùng trạng thái hiện tại của nó, cho component. */
export function useMemberPtActions() {
  const actions = useMemo(() => memberPtActions(), [])
  const ledger = useSyncExternalStore(actions.subscribe, actions.getSnapshot)
  return { actions, ledger }
}
