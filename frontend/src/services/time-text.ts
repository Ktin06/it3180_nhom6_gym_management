/**
 * Ngày YYYY-MM-DD có năm đúng 4 chữ số và có thật trên lịch. Ô nhập ngày của trình duyệt vẫn nhận năm 5 hoặc 6 chữ
 * số (10000-12-05); chuỗi đó làm `Date.parse` trả NaN và `toISOString` ném RangeError, nên phải loại trước khi tính.
 */
export function isIsoDate(value: string): boolean {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value)
  if (!match) return false
  const [year, month, day] = [Number(match[1]), Number(match[2]), Number(match[3])]
  const date = new Date(Date.UTC(year, month - 1, day))
  return (
    date.getUTCFullYear() === year && date.getUTCMonth() === month - 1 && date.getUTCDate() === day
  )
}

/** Câu báo khi ô ngày không hợp lệ, dùng chung cho mọi form có ô ngày. */
export const INVALID_DATE_TEXT = 'Nhập ngày hợp lệ, năm gồm 4 chữ số.'

/**
 * Giờ "HH:mm:ss" của API để hiện cho người đọc: bỏ giây khi giây là 00, giữ nguyên khi khác 00. Giờ có giây lẻ mà hiện
 * thành HH:mm sẽ sớm hơn giờ thực tế tới 59 giây, người đọc tin vào giờ đó rồi bị máy chủ từ chối.
 */
export function displayClock(time: string): string {
  const match = /^(\d{2}:\d{2})(?::(\d{2}))?/.exec(time)
  if (!match) return time
  return match[2] && match[2] !== '00' ? `${match[1]}:${match[2]}` : match[1]
}
