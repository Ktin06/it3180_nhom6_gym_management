import { render, screen } from '@testing-library/react'
import { Grid } from 'antd'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, expect, it, vi } from 'vitest'
import { StaffLayout } from './StaffLayout'

vi.mock('../auth/useAuth', () => ({
  useAuth: () => ({ user: { role: 'BRANCH_MANAGER' } }),
}))

vi.mock('../features/branches/api/branches-api', () => ({
  branchesApi: { list: () => new Promise(() => {}) },
}))

afterEach(() => vi.restoreAllMocks())

it.each([
  ['/classes/17/diem-danh', 'Lớp học (F8)'],
  ['/hoa-don/5', 'Thanh toán (F5)'],
  ['/classes/dat-ho', 'Đặt lớp hộ'],
  ['/classes-archive', undefined],
])('chọn mục menu theo phần đường dẫn khớp cụ thể nhất với %s', (path, expected) => {
  vi.spyOn(Grid, 'useBreakpoint').mockReturnValue({ lg: true })
  render(
    <MemoryRouter initialEntries={[path]}>
      <StaffLayout />
    </MemoryRouter>,
  )

  const selected = screen
    .getAllByRole('menuitem')
    .filter((item) => item.classList.contains('ant-menu-item-selected'))
  expect(selected.map((item) => item.textContent)).toEqual(expected ? [expected] : [])
})
