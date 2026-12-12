import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { PayrollRow, PayrollTotals } from '../types/hr'
import { PayrollTable } from './PayrollTable'

const an: PayrollRow = {
  payrollId: 31,
  staffId: 4,
  staffCode: 'NV004',
  fullName: 'Trần Văn An',
  role: 'TRAINER',
  scheduledShifts: 24,
  absentShifts: 2,
  lateShifts: 1,
  earlyLeaveShifts: 0,
  ptSessionsDone: 10,
  baseAmount: 6_000_000,
  commissionAmount: 300_000,
  deduction: 500_000,
  total: 5_800_000,
  status: 'DRAFT',
}

const binh: PayrollRow = {
  ...an,
  payrollId: 32,
  staffId: 5,
  staffCode: 'NV005',
  fullName: 'Trần Thị Bình',
  role: 'RECEPTIONIST',
  baseAmount: 5_000_000,
  commissionAmount: 0,
  deduction: 192_308,
  total: 4_807_692,
  status: 'CONFIRMED',
}

const ha: PayrollRow = {
  ...an,
  payrollId: 33,
  staffId: 1,
  staffCode: 'NV001',
  fullName: 'Lê Thu Hà',
  role: 'BRANCH_MANAGER',
  baseAmount: 12_000_000,
  commissionAmount: 0,
  deduction: 0,
  total: 12_000_000,
  status: 'PAID',
}

const totals: PayrollTotals = {
  baseAmount: 23_000_000,
  commissionAmount: 300_000,
  deduction: 692_308,
  total: 22_607_692,
}

const cells = (name: string) =>
  within(screen.getByRole('row', { name: new RegExp(name) }))
    .getAllByRole('cell')
    .map((cell) => cell.textContent)

describe('Bảng lương tháng (F13, M-13b)', () => {
  it('TC-F13.5.1-01c: mỗi dòng đủ cột theo thứ tự, tiền định dạng đồng', () => {
    render(<PayrollTable rows={[an]} totals={totals} />)

    expect(screen.getAllByRole('columnheader').map((header) => header.textContent)).toEqual([
      'Mã NV',
      'Họ tên',
      'Vai trò',
      'Lương cứng',
      'Số ca',
      'Vắng',
      'Đi muộn',
      'Về sớm',
      'Buổi PT',
      'Hoa hồng',
      'Khấu trừ',
      'Tổng',
      'Trạng thái',
    ])
    expect(cells('Trần Văn An')).toEqual([
      'NV004',
      'Trần Văn An',
      'Huấn luyện viên',
      '6.000.000 đ',
      '24',
      '2',
      '1',
      '0',
      '10',
      '300.000 đ',
      '500.000 đ',
      '5.800.000 đ',
      'Nháp',
    ])
  })

  it('TC-F13.5.2-09b: có dòng tổng cộng bốn cột tiền và nhãn trạng thái từng dòng', () => {
    render(<PayrollTable rows={[ha, binh, an]} totals={totals} />)

    expect(cells('Tổng cộng')).toEqual([
      'Tổng cộng',
      '23.000.000 đ',
      '',
      '300.000 đ',
      '692.308 đ',
      '22.607.692 đ',
      '',
    ])
    expect(cells('Lê Thu Hà').at(-1)).toBe('Đã trả')
    expect(cells('Trần Thị Bình').at(-1)).toBe('Đã chốt')
    expect(cells('Trần Văn An').at(-1)).toBe('Nháp')
  })
})
