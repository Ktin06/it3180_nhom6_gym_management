import { describe, expect, it } from 'vitest'
import { displayClock, isIsoDate } from './time-text'

describe('ngày và giờ dạng chuỗi', () => {
  it('chỉ nhận ngày YYYY-MM-DD có năm 4 chữ số và có thật trên lịch', () => {
    expect(isIsoDate('2026-12-05')).toBe(true)
    expect(isIsoDate('2028-02-29')).toBe(true)
    for (const value of [
      '',
      '10000-12-05',
      '275760-09-13',
      '0050-01-01',
      '2026-13-01',
      '2026-02-30',
      '2027-02-29',
      '2026-1-5',
      '2026-12-05T00:00',
    ])
      expect(isIsoDate(value), value).toBe(false)
  })

  it('giờ hiện bỏ giây khi giây là 00 và giữ giây khi khác 00', () => {
    expect(displayClock('08:00:00')).toBe('08:00')
    expect(displayClock('08:00')).toBe('08:00')
    expect(displayClock('08:00:30')).toBe('08:00:30')
    expect(displayClock('18:05:01.500')).toBe('18:05:01')
    expect(displayClock('không phải giờ')).toBe('không phải giờ')
  })
})
