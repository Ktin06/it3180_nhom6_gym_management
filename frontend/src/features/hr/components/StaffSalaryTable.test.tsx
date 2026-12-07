import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { StaffMember } from '../types/hr'
import { SalaryFormModal } from './SalaryFormModal'
import { StaffSalaryTable } from './StaffSalaryTable'

const member = (overrides: Partial<StaffMember>): StaffMember => ({
  id: 1,
  staffCode: 'NV001',
  fullName: 'Lê Thu Hà',
  role: 'BRANCH_MANAGER',
  phone: '0901234567',
  baseSalary: 12_000_000,
  commissionPercent: null,
  canEditSalary: false,
  ...overrides,
})

const staff = [
  member({}),
  member({
    id: 2,
    staffCode: 'NV002',
    fullName: 'Trần Thị Bình',
    role: 'RECEPTIONIST',
    baseSalary: 5_000_000,
    canEditSalary: true,
  }),
  member({
    id: 4,
    staffCode: 'NV004',
    fullName: 'Trần Văn An',
    role: 'TRAINER',
    baseSalary: 6_000_000,
    commissionPercent: 10,
    canEditSalary: true,
  }),
]

const row = (name: string) => screen.getByRole('row', { name: new RegExp(name) })

describe('Danh sách nhân viên và sửa lương (F13)', () => {
  it('TC-F13.4.1-01b: hiện đủ cột, "—" khi không có hoa hồng, ẩn nút khi không được sửa', () => {
    render(<StaffSalaryTable staff={staff} state={() => ({})} onEdit={() => {}} />)

    expect(within(row('Lê Thu Hà')).getByText('—')).toBeVisible()
    expect(within(row('Lê Thu Hà')).getByText('Quản lý chi nhánh')).toBeVisible()
    expect(within(row('Lê Thu Hà')).queryByRole('button')).not.toBeInTheDocument()
    expect(within(row('Trần Thị Bình')).getByText('5.000.000 đ')).toBeVisible()
    expect(within(row('Trần Thị Bình')).getByText('—')).toBeVisible()
    expect(within(row('Trần Văn An')).getByText('10%')).toBeVisible()
    expect(within(row('Trần Văn An')).getByText('NV004')).toBeVisible()
    expect(within(row('Trần Văn An')).getByRole('button', { name: 'Sửa lương' })).toBeEnabled()
  })

  it('TC-F13.4.1-02b: gửi lương cứng và tỷ lệ đúng như đã gõ, nhận dấu phẩy thập phân', async () => {
    const onSubmit = vi.fn()
    render(
      <SalaryFormModal
        member={staff[2]}
        saving={false}
        blocked={false}
        onSubmit={onSubmit}
        onClose={() => {}}
      />,
    )
    const user = userEvent.setup()
    await user.clear(screen.getByLabelText('Lương cứng (đ)'))
    await user.type(screen.getByLabelText('Lương cứng (đ)'), '6.500.000')
    await user.clear(screen.getByLabelText('Tỷ lệ hoa hồng (%)'))
    await user.type(screen.getByLabelText('Tỷ lệ hoa hồng (%)'), '12,5')
    await user.click(screen.getByRole('button', { name: 'Lưu lương' }))

    expect(onSubmit).toHaveBeenCalledWith({ baseSalary: 6_500_000, commissionPercent: 12.5 })
  })

  it('TC-F13.4.1-03b: chặn lương và tỷ lệ ngoài biên', async () => {
    const onSubmit = vi.fn()
    render(
      <SalaryFormModal
        member={staff[2]}
        saving={false}
        blocked={false}
        onSubmit={onSubmit}
        onClose={() => {}}
      />,
    )
    const user = userEvent.setup()
    const salary = screen.getByLabelText('Lương cứng (đ)')
    const percent = screen.getByLabelText('Tỷ lệ hoa hồng (%)')
    for (const value of ['-1', '6500000.5', '1000000001']) {
      await user.clear(salary)
      await user.type(salary, value)
      await user.click(screen.getByRole('button', { name: 'Lưu lương' }))
      expect(
        screen.getByText('Lương cứng là số nguyên từ 0 đến 1.000.000.000 đ.'),
      ).toBeInTheDocument()
    }
    await user.clear(salary)
    await user.type(salary, '0')
    for (const value of ['100,01', '12,345']) {
      await user.clear(percent)
      await user.type(percent, value)
      await user.click(screen.getByRole('button', { name: 'Lưu lương' }))
      expect(
        screen.getByText('Tỷ lệ hoa hồng từ 0 đến 100%, tối đa 2 chữ số thập phân.'),
      ).toBeInTheDocument()
    }
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('TC-F13.4.1-04b: người không phải huấn luyện viên không có ô tỷ lệ', async () => {
    const onSubmit = vi.fn()
    render(
      <SalaryFormModal
        member={staff[1]}
        saving={false}
        blocked={false}
        onSubmit={onSubmit}
        onClose={() => {}}
      />,
    )
    expect(screen.queryByLabelText('Tỷ lệ hoa hồng (%)')).not.toBeInTheDocument()
    await userEvent.setup().click(screen.getByRole('button', { name: 'Lưu lương' }))
    expect(onSubmit).toHaveBeenCalledWith({ baseSalary: 5_000_000, commissionPercent: null })
  })
})
