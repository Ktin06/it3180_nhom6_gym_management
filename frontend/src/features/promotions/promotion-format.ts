import { isIsoDate } from '../../services/time-text'
import type { PromotionDisplayStatus } from './types/promotion'

export const promotionStatuses: Record<PromotionDisplayStatus, { label: string; color: string }> = {
  RUNNING: { label: 'Đang chạy', color: 'green' },
  SCHEDULED: { label: 'Chưa bắt đầu', color: 'blue' },
  EXPIRED: { label: 'Hết hạn', color: 'gold' },
  USED_UP: { label: 'Hết lượt', color: 'orange' },
  INACTIVE: { label: 'Đã ngừng', color: 'default' },
}

const vnDateTime = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Ho_Chi_Minh',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
})

export function promotionInputTime(iso: string): string {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return ''
  const local = vnDateTime.format(date).replace(' ', 'T')
  return local.replace(/:00$/, '')
}

export function displayPromotionTime(iso: string): string {
  const [date, time] = promotionInputTime(iso).split('T')
  return date && time ? `${date.split('-').reverse().join('/')} ${time}` : iso
}

export function promotionRequestTime(local: string, original?: string): string | undefined {
  const [date, time] = local.split('T')
  if (!isIsoDate(date) || !time || !/^(?:[01]\d|2[0-3]):[0-5]\d(?::[0-5]\d)?$/.test(time)) {
    return undefined
  }
  // Preserve seconds and fractional seconds sent by the server when a date is left unchanged.
  if (original && local.replace(/^(.*T\d{2}:\d{2}):00$/, '$1') === promotionInputTime(original)) {
    return original
  }
  const clock = time.length === 5 ? `${time}:00` : time
  return `${date}T${clock}+07:00`
}
