import { describe, expect, it } from 'vitest'
import { auditActionLabel, entityLabels, formatAuditValue } from '../labels'

describe('Nhãn và giá trị ở màn nhật ký (BR-F17-08, BR-F17-10)', () => {
  it.each([
    ['ADJUST_STOCK', 'Điều chỉnh kho'],
    ['EARLY_END', 'Kết thúc sớm'],
    ['COMPLETE', 'Hoàn thành'],
  ])('TC-F17.2.1-06c: hành động %s hiện nhãn "%s"', (action, label) => {
    expect(auditActionLabel(action, 'inventories')).toBe(label)
  })

  it('TC-F17.2.1-06d: bảng shifts hiện nhãn "Ca làm"', () => {
    expect(entityLabels.get('shifts')).toBe('Ca làm')
  })

  it.each([
    ['ISO giờ UTC', '2026-12-25T03:00:00Z'],
    ['ISO có múi giờ', '2026-12-25T10:00:00+07:00'],
    ['PostgreSQL giờ UTC', '2026-12-25 03:00:00+00'],
    ['PostgreSQL giờ Việt Nam, có phần lẻ giây', '2026-12-25 10:00:00.123456+07'],
  ])('TC-F17.3.1-01c: thời điểm dạng %s hiện theo giờ Việt Nam', (_, value) => {
    expect(formatAuditValue('lockedUntil', value)).toBe('25/12/2026 10:00:00')
  })

  it('TC-F17.3.1-01d: giá trị rỗng hiện dấu gạch, chữ và ngày thường giữ nguyên', () => {
    expect(formatAuditValue('maxDiscount', null)).toBe('—')
    expect(formatAuditValue('maxDiscount', undefined)).toBe('—')
    expect(formatAuditValue('name', 'Gói 3 tháng')).toBe('Gói 3 tháng')
    expect(formatAuditValue('startDate', '2026-12-25')).toBe('2026-12-25')
  })

  it('TC-F17.3.1-01e: lương và tiền giảm có dấu chấm; mức giảm phần trăm thì không', () => {
    expect(formatAuditValue('baseSalary', 8000000)).toBe('8.000.000')
    expect(formatAuditValue('discount', 50000)).toBe('50.000')
    expect(formatAuditValue('maxDiscount', 100000)).toBe('100.000')
    expect(formatAuditValue('value', 50000, { type: 'FIXED' })).toBe('50.000')
    expect(formatAuditValue('value', 15, { type: 'PERCENT' })).toBe('15')
  })
})
