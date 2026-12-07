import { formatVnDate } from '../trainer/trainer-time'
import type { CalendarSession } from './class-api'
import { classDateKey, classTimeRange } from './class-time'

export type SessionChange = 'time' | 'room' | 'capacity'

export const changeTitles: Record<SessionChange, string> = {
  time: 'Đổi giờ',
  room: 'Đổi phòng',
  capacity: 'Sửa sức chứa',
}

const changeVerbs: Record<SessionChange | 'cancel', string> = {
  time: 'đổi giờ',
  room: 'đổi phòng',
  capacity: 'sửa sức chứa',
  cancel: 'hủy',
}

/**
 * Yêu cầu thay đổi một buổi, viết cho người đọc: việc gì, buổi nào, chi nhánh nào, giờ nào lúc gửi. Ghi vào câu báo kết
 * quả để câu đó tự nói rõ nó là của buổi nào dù hiện cạnh buổi khác hay sau khi đổi chi nhánh.
 */
export function sessionRequestTitle(change: SessionChange | 'cancel', session: CalendarSession) {
  const day = formatVnDate(classDateKey(session.startAt))
  const when = classTimeRange(session.startAt, session.endAt)
  return `Lượt ${changeVerbs[change]} buổi ${session.className} (${session.branchName}) lúc ${when} ngày ${day}`
}

const DAY_MS = 86_400_000
// Giờ Việt Nam là UTC+7, không đổi mùa.
const VN_OFFSET_MS = 7 * 3_600_000
const utcMidnight = (date: string) => Date.parse(`${date}T00:00:00Z`)

/** Số ngày từ `from` tới `to` (YYYY-MM-DD); âm khi `to` đứng trước. */
export const dayDiff = (from: string, to: string) =>
  Math.round((utcMidnight(to) - utcMidnight(from)) / DAY_MS)

/** Ngày YYYY-MM-DD sau `date` đúng `days` ngày. */
export const shiftDate = (date: string, days: number) =>
  new Date(utcMidnight(date) + days * DAY_MS).toISOString().slice(0, 10)

/**
 * Mốc gửi lên API cho một đầu của buổi. `latest` là chuỗi API đã trả cho đầu đó, `date` là ngày (YYYY-MM-DD) đang hiện
 * trên form, `time` là giờ HH:mm người dùng đã gõ, hoặc `undefined` khi họ chưa sửa ô giờ. Ô giờ chưa sửa thì giữ
 * nguyên giờ của `latest`, kể cả giây và phần nghìn giây; ngày và giờ đều khớp `latest` thì gửi lại đúng chuỗi API đã
 * trả. Ô giờ đã sửa thì lấy giờ vừa gõ, kể cả khi nó trùng giờ đang hiện: người dùng đã chủ ý nhập giờ đó.
 */
export function sessionInstant(latest: string, date: string, time?: string) {
  const timeOfDay =
    time === undefined
      ? (Date.parse(latest) + VN_OFFSET_MS) % DAY_MS
      : (Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5))) * 60_000
  const at = utcMidnight(date) - VN_OFFSET_MS + timeOfDay
  if (at === Date.parse(latest)) return { at, text: latest }
  const local = new Date(at + VN_OFFSET_MS).toISOString()
  return { at, text: `${local.slice(0, at % 1000 === 0 ? 19 : 23)}+07:00` }
}
