import { classClock } from './class-time'

export type SessionChange = 'time' | 'room' | 'capacity'

export const changeTitles: Record<SessionChange, string> = {
  time: 'Đổi giờ',
  room: 'Đổi phòng',
  capacity: 'Sửa sức chứa',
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
 * Mốc gửi lên API cho một đầu của buổi, từ ngày và giờ Việt Nam trên form. Ngày và giờ đều không sửa thì gửi lại đúng
 * chuỗi API đã trả. Chỉ sửa ngày thì giữ nguyên phần giờ, kể cả giây. Sửa giờ thì lấy giờ vừa nhập.
 */
export function sessionInstant(original: string, date: string, time: string) {
  const timeOfDay =
    time === classClock(original)
      ? (Date.parse(original) + VN_OFFSET_MS) % DAY_MS
      : (Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5))) * 60_000
  const at = utcMidnight(date) - VN_OFFSET_MS + timeOfDay
  if (at === Date.parse(original)) return { at, text: original }
  const local = new Date(at + VN_OFFSET_MS).toISOString()
  return { at, text: `${local.slice(0, at % 1000 === 0 ? 19 : 23)}+07:00` }
}
