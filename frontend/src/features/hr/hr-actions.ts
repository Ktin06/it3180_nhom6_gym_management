import type { ClassActionsSnapshot, RowKey } from '../classes/class-actions'

/**
 * Câu server từ chối lần gửi làm từ chính form đang mở (có kết quả sau mốc `openedAt`). Lỗi của lần mở form trước
 * không dính sang form mới; nó vẫn còn ở câu báo trên trang.
 */
export function formError(ledger: ClassActionsSnapshot, row: RowKey, openedAt: number) {
  if ((ledger.settled.get(row)?.revision ?? 0) <= openedAt) return undefined
  return ledger.notices.filter((notice) => notice.row === row && notice.type === 'error').at(-1)
    ?.text
}
