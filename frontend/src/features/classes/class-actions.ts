import { useCallback, useMemo, useState, useSyncExternalStore } from 'react'
import { getSessionEpoch } from '../../auth/session-store'
import { useRemoteQuery } from '../../services/use-remote-query'
import { trainerApiDetailMessage } from '../trainer/api/trainer-api'

/**
 * Thao tác ghi của màn quản lý lớp được theo dõi ở đây, ngoài component. Màn bị gỡ khi sang trang khác, phần buổi học
 * của chủ chuỗi bị gỡ khi đổi chi nhánh: nếu khóa và kết quả nằm trong component thì phần vừa mở lại không biết gì về
 * yêu cầu còn chờ, gửi được yêu cầu thứ hai và không hiện kết quả khi yêu cầu đầu xong.
 */

/**
 * Mỗi nhóm một sổ riêng, mỗi lúc một thao tác ghi: buổi học, lịch lặp, gỡ khóa đặt lớp (F8); ca làm, lương, bảng
 * lương (F13); danh mục huy hiệu (F19).
 */
export type ClassActionScope =
  'sessions' | 'schedules' | 'booking-locks' | 'shifts' | 'salaries' | 'payrolls' | 'badges'

/** Dòng mà thao tác tác động: id của buổi, lịch hoặc hội viên, tháng lương (202611); `new` là lịch lặp đang tạo. */
export type RowKey = number | 'new'

export interface ClassNotice {
  key: number
  type: 'success' | 'error'
  /**
   * Yêu cầu nào: việc gì, ở buổi, lịch hoặc hội viên nào. Kết quả có thể hiện khi người dùng đã chuyển chi nhánh, tab
   * hay sang dòng khác, nên tự nó phải nói rõ nó là của yêu cầu nào.
   */
  title: string
  text: string
  row: RowKey
}

export interface ClassActionsSnapshot {
  /** Tăng mỗi khi một thao tác có kết quả. Danh sách tải trước mốc này chưa phản ánh kết quả đó. */
  revision: number
  /** Thao tác đang chờ phản hồi: dòng nào, việc gì. */
  pending?: { row: RowKey; what: string }
  /** Kết quả gần nhất của từng dòng kèm mốc lúc có kết quả; `status` là trạng thái mới nếu thao tác đổi trạng thái. */
  settled: ReadonlyMap<RowKey, { revision: number; status?: string }>
  /**
   * Kết quả các thao tác. Câu báo lỗi còn đó tới khi người dùng đóng hoặc thao tác lại trên đúng dòng đó; câu báo
   * thành công còn tới khi đóng hoặc có thao tác mới.
   */
  notices: readonly ClassNotice[]
}

export interface ClassJob {
  row: RowKey
  /** Tên việc, để dòng biết nút nào đang gửi. */
  what: string
  /** Yêu cầu này là gì, viết cho người đọc; ghi vào mọi câu báo kết quả của nó, kể cả khi bị từ chối. */
  title: string
  action: () => Promise<void>
  success: string
  /** Trạng thái của dòng sau khi thao tác thành công, dùng cho tới khi danh sách mới về. */
  becomes?: string
  /** Xét lại điều kiện ngay lúc bấm; trả về câu từ chối thì không gửi yêu cầu. */
  refuse?: () => string | undefined
}

export interface ClassActions {
  subscribe(listener: () => void): () => void
  getSnapshot(): ClassActionsSnapshot
  /** Chạy một thao tác ghi; trả về `true` khi máy chủ nhận. Đang có thao tác khác chờ thì bỏ qua. */
  run(job: ClassJob): Promise<boolean>
  dismissNotice(key: number): void
}

function createClassActions(): ClassActions {
  let state: ClassActionsSnapshot = { revision: 0, settled: new Map(), notices: [] }
  const listeners = new Set<() => void>()
  let lastNoticeKey = 0

  function update(change: (state: ClassActionsSnapshot) => ClassActionsSnapshot) {
    state = change(state)
    for (const listener of [...listeners]) listener()
  }

  const notice = (
    row: RowKey,
    title: string,
    type: ClassNotice['type'],
    text: string,
  ): ClassNotice => ({
    key: ++lastNoticeKey,
    type,
    title,
    text,
    row,
  })

  /**
   * Thông báo còn lại khi một việc mới bắt đầu. Câu báo thành công cũ đã xong vai trò (danh sách đã phản ánh nó);
   * câu báo lỗi của dòng khác thì giữ, vì người dùng có thể chưa kịp đọc.
   */
  const carriedOver = (row: RowKey, notices: readonly ClassNotice[]) =>
    notices.filter((item) => item.type === 'error' && item.row !== row)

  return {
    subscribe(listener) {
      listeners.add(listener)
      return () => {
        listeners.delete(listener)
      }
    },
    getSnapshot: () => state,

    async run({ row, what, title, action, success, becomes, refuse }) {
      if (state.pending) return false
      const refusal = refuse?.()
      if (refusal !== undefined) {
        update((current) => ({
          ...current,
          notices: [...carriedOver(row, current.notices), notice(row, title, 'error', refusal)],
        }))
        return false
      }
      update((current) => ({
        ...current,
        pending: { row, what },
        notices: carriedOver(row, current.notices),
      }))

      let saved = true
      let result: ClassNotice
      try {
        await action()
        result = notice(row, title, 'success', success)
      } catch (cause) {
        saved = false
        result = notice(row, title, 'error', trainerApiDetailMessage(cause))
      }
      update((current) => {
        // Thành công hay bị từ chối thì dữ liệu trên máy chủ đều có thể đã khác danh sách đang hiện.
        const revision = current.revision + 1
        return {
          revision,
          pending: undefined,
          settled: new Map(current.settled).set(row, {
            revision,
            status: saved ? becomes : undefined,
          }),
          notices: [...current.notices, result],
        }
      })
      return saved
    },

    dismissNotice(key) {
      update((current) => ({
        ...current,
        notices: current.notices.filter((item) => item.key !== key),
      }))
    },
  }
}

let current: { epoch: number; byScope: Map<ClassActionScope, ClassActions> } | undefined

/**
 * Sổ thao tác của một nhóm trong phiên đăng nhập hiện tại. Người đăng nhập sau trên cùng tab bắt đầu sổ mới, không
 * thấy khóa hay thông báo của phiên trước.
 */
export function classActionsFor(scope: ClassActionScope): ClassActions {
  const epoch = getSessionEpoch()
  if (current?.epoch !== epoch) current = { epoch, byScope: new Map() }
  let actions = current.byScope.get(scope)
  if (!actions) {
    actions = createClassActions()
    current.byScope.set(scope, actions)
  }
  return actions
}

/** Sổ thao tác cùng trạng thái hiện tại của nó, cho component. */
export function useClassActions(scope: ClassActionScope) {
  const actions = useMemo(() => classActionsFor(scope), [scope])
  const ledger = useSyncExternalStore(actions.subscribe, actions.getSnapshot)
  return { actions, ledger, busy: ledger.pending !== undefined }
}

/**
 * Trạng thái của một dòng, tính cả kết quả mà danh sách đang hiện chưa kịp phản ánh. Từ lúc gửi tới khi danh sách tải
 * sau đó lên màn, dòng bị khóa; thao tác đổi trạng thái (hủy buổi, ngừng lịch) thành công thì có ngay trạng thái mới.
 */
export function rowState(ledger: ClassActionsSnapshot, row: RowKey, dataRevision: number) {
  const sending = ledger.pending?.row === row ? ledger.pending.what : undefined
  const settled = ledger.settled.get(row)
  const outdated = settled !== undefined && settled.revision > dataRevision
  return {
    sending,
    becomes: outdated ? settled.status : undefined,
    locked: sending !== undefined || outdated,
  }
}

/**
 * Hộp thoại xác nhận đặt ngay trong vùng nút của dòng thay vì ở cuối trang. Dòng dịch chuyển (thông báo chèn phía
 * trên, danh sách tải lại) thì hộp thoại đi theo, không trỏ sang dòng khác.
 */
export const besideTrigger = (trigger: HTMLElement) => trigger.parentElement ?? document.body

/**
 * Danh sách gắn mốc của sổ thao tác lúc bắt đầu tải. Mốc đổi (một thao tác vừa có kết quả) thì danh sách tải lại tại
 * chỗ theo bộ lọc đang chọn. Cùng bộ lọc thì danh sách gần nhất được giữ trong lúc tải lại và cả khi lần tải lại lỗi,
 * để form hay hộp thoại đang mở ở dòng khác không bị gỡ khỏi màn; đổi bộ lọc thì không giữ.
 */
export function useStampedList<Q, T>(
  load: (query: Q) => Promise<T>,
  initialQuery: Q,
  revision: number,
) {
  const stamped = useCallback(
    async (query: Q) => ({ revision, query, data: await load(query) }),
    [load, revision],
  )
  const remote = useRemoteQuery(stamped, initialQuery)
  const [kept, setKept] = useState<typeof remote.data>()
  if (remote.data && remote.data !== kept) setKept(remote.data)
  const shown = remote.data ?? (kept && Object.is(kept.query, remote.query) ? kept : undefined)
  return {
    query: remote.query,
    changeQuery: remote.changeQuery,
    reload: remote.reload,
    error: remote.error,
    /** Chỉ là đang tải khi chưa có gì để hiện. */
    loading: remote.loading && !shown,
    shown,
  }
}
