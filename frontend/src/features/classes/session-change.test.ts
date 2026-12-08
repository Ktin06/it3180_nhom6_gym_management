import { describe, expect, it } from 'vitest'
import { dayDiff, sessionInstant, shiftDate } from './session-change'

describe('mốc giờ gửi lên khi đổi giờ buổi học', () => {
  it('ngày và giờ đều không sửa thì trả đúng chuỗi API đã trả, kể cả phần giây và phần nghìn giây', () => {
    for (const original of [
      '2026-12-05T11:00:00Z',
      '2026-12-05T11:00:30.250Z',
      '2026-12-05T18:00:30+07:00',
    ])
      expect(sessionInstant(original, '2026-12-05')).toEqual({
        at: Date.parse(original),
        text: original,
      })
  })

  it('sửa giờ thì lấy giờ vừa nhập theo giờ Việt Nam, giây về 0', () => {
    expect(sessionInstant('2026-12-05T11:00:30Z', '2026-12-05', '17:30')).toEqual({
      at: Date.parse('2026-12-05T10:30:00Z'),
      text: '2026-12-05T17:30:00+07:00',
    })
  })

  it('giờ đã nhập trùng giờ đang hiện của buổi có giây lẻ vẫn là giờ vừa nhập, giây về 0', () => {
    expect(sessionInstant('2026-12-05T11:00:30Z', '2026-12-05', '18:00').text).toBe(
      '2026-12-05T18:00:00+07:00',
    )
  })

  it('chỉ sửa ngày thì giữ nguyên giờ trong ngày, kể cả giây và phần nghìn giây', () => {
    expect(sessionInstant('2026-12-05T11:00:30Z', '2026-12-07').text).toBe(
      '2026-12-07T18:00:30+07:00',
    )
    expect(sessionInstant('2026-12-05T11:00:30.250Z', '2026-12-07').text).toBe(
      '2026-12-07T18:00:30.250+07:00',
    )
  })

  it('giờ sau nửa đêm giờ Việt Nam vẫn rơi đúng ngày đã chọn', () => {
    // 00:30 ngày 06/12 giờ Việt Nam là 17:30 ngày 05/12 giờ UTC.
    const original = '2026-12-05T17:30:45Z'
    expect(sessionInstant(original, '2026-12-06').text).toBe(original)
    expect(sessionInstant(original, '2026-12-08').text).toBe('2026-12-08T00:30:45+07:00')
    expect(sessionInstant(original, '2026-12-06', '00:45').text).toBe('2026-12-06T00:45:00+07:00')
  })

  it('tính khoảng cách ngày và dời ngày qua ranh giới tháng, năm', () => {
    expect(dayDiff('2026-12-05', '2026-12-06')).toBe(1)
    expect(dayDiff('2026-12-31', '2027-01-01')).toBe(1)
    expect(dayDiff('2026-12-05', '2026-12-04')).toBe(-1)
    expect(shiftDate('2026-12-31', 1)).toBe('2027-01-01')
    expect(shiftDate('2027-03-01', -1)).toBe('2027-02-28')
    expect(shiftDate('2026-12-05', 0)).toBe('2026-12-05')
  })
})
