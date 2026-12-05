import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { AxiosError } from 'axios'
import { ConfigProvider } from 'antd'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { useAuth } from '../../../auth/useAuth'
import { http } from '../../../services/http'
import { MembershipChangesPage } from '../pages/MembershipChangesPage'

vi.mock('../../../auth/useAuth')
const freeze = {
  id: 5,
  membershipId: 12,
  memberId: 30,
  memberName: 'Nguyễn An',
  packageName: 'Gói 3 tháng',
  fromDate: '2026-12-10',
  toDate: '2026-12-24',
  days: 15,
  reason: 'Công tác',
  status: 'PENDING',
  requestedByName: 'Lễ tân B',
}
function show(role = 'RECEPTIONIST') {
  vi.mocked(useAuth).mockReturnValue({ user: { role } } as ReturnType<typeof useAuth>)
  render(
    <MemoryRouter>
      <ConfigProvider theme={{ token: { motion: false } }}>
        <MembershipChangesPage />
      </ConfigProvider>
    </MemoryRouter>,
  )
}
beforeEach(() => {
  vi.spyOn(http, 'get').mockImplementation(async (path) => ({
    data: {
      content: path === '/membership-freezes' ? [freeze] : [],
      page: 0,
      size: 20,
      totalElements: path === '/membership-freezes' ? 1 : 0,
      totalPages: 1,
    },
  }))
})

it('TC-F15.2.1-07b: đang chờ duyệt thì chỉ gửi một POST và giữ bộ lọc hiện tại', async () => {
  let finish = () => {}
  const post = vi.spyOn(http, 'post').mockImplementation(
    () =>
      new Promise((resolve) => {
        finish = () => resolve({ data: { id: 5, status: 'APPROVED' } })
      }),
  )
  show('BRANCH_MANAGER')
  fireEvent.change(screen.getByLabelText('Trạng thái'), { target: { value: 'PENDING' } })
  fireEvent.click(screen.getByRole('button', { name: 'Lọc' }))
  fireEvent.click(await screen.findByRole('button', { name: 'Duyệt' }))
  const confirm = within(await screen.findByRole('dialog')).getByRole('button', {
    name: 'Xác nhận',
  })
  fireEvent.click(confirm)
  fireEvent.click(confirm)
  expect(screen.getByRole('tab', { name: 'Chuyển nhượng' })).toHaveAttribute(
    'aria-disabled',
    'true',
  )
  expect(screen.getByRole('button', { name: 'Lọc' })).toBeDisabled()
  await act(async () => finish())
  expect(post).toHaveBeenCalledTimes(1)
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/membership-freezes', {
      params: { page: 0, size: 20, status: 'PENDING' },
    }),
  )
})

it.each([
  ['reject', 'Từ chối'],
  ['cancel', 'Hủy yêu cầu'],
])('TC-F15.2.1-06b: xác nhận %s và hiển thị lỗi API để thử lại', async (action, label) => {
  const error = new AxiosError('Conflict')
  Object.assign(error, { response: { status: 409, data: { detail: 'Yêu cầu đã được xử lý.' } } })
  const post = vi.spyOn(http, 'post').mockRejectedValue(error)
  show('BRANCH_MANAGER')
  fireEvent.click(await screen.findByRole('button', { name: label }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  await waitFor(() =>
    expect(within(screen.getByRole('dialog')).getByText('Yêu cầu đã được xử lý.')).toBeVisible(),
  )
  expect(post).toHaveBeenCalledWith(`/membership-freezes/5/${action}`)
  await waitFor(() => expect(screen.getByRole('dialog')).toBeVisible())
})

it('TC-F15.3.1-04b: lễ tân không được kết thúc bảo lưu đã duyệt', async () => {
  vi.mocked(http.get).mockResolvedValue({
    data: {
      content: [{ ...freeze, status: 'APPROVED', toDate: '2099-12-31' }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    },
  })
  show()
  await screen.findByText('Đã duyệt', { selector: '.ant-tag' })
  expect(screen.queryByRole('button', { name: 'Kết thúc bảo lưu' })).not.toBeInTheDocument()
})
afterEach(() => vi.restoreAllMocks())
it('TC-F15.1.1-01b: lễ tân gửi đúng mã gói, ngày và lý do, không có nút duyệt', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: freeze })
  show()
  await screen.findByText('Nguyễn An')
  expect(screen.queryByRole('button', { name: 'Duyệt' })).not.toBeInTheDocument()
  fireEvent.change(screen.getByLabelText('Mã gói hội viên'), { target: { value: '12' } })
  fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-10' } })
  fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '2026-12-24' } })
  fireEvent.change(screen.getByLabelText('Lý do'), { target: { value: 'Công tác' } })
  fireEvent.click(screen.getByRole('button', { name: 'Gửi yêu cầu bảo lưu' }))
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/membership-freezes', {
      membershipId: 12,
      fromDate: '2026-12-10',
      toDate: '2026-12-24',
      reason: 'Công tác',
    }),
  )
})
it('TC-F15.2.1-01b: quản lý xác nhận duyệt và gửi yêu cầu một lần', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: { id: 5, status: 'APPROVED' } })
  show('BRANCH_MANAGER')
  fireEvent.click(await screen.findByRole('button', { name: 'Duyệt' }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  await waitFor(() => expect(post).toHaveBeenCalledWith('/membership-freezes/5/approve'))
})
it('TC-F15.4.1-09b: chủ chuỗi chỉ xem và quyết định, không có form tạo hay thu tiền', async () => {
  show('SUPER_ADMIN')
  await screen.findByText('Nguyễn An')
  expect(screen.queryByRole('button', { name: 'Gửi yêu cầu bảo lưu' })).not.toBeInTheDocument()
  fireEvent.click(screen.getByRole('tab', { name: 'Chuyển nhượng' }))
  expect(screen.queryByRole('button', { name: 'Tạo chuyển nhượng' })).not.toBeInTheDocument()
})
it('TC-F15.4.1-01b: tạo chuyển nhượng bằng đúng mã, phí lấy từ phản hồi và mở hóa đơn', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({
    data: { id: 3, invoiceId: 88, invoiceCode: 'HD000088', fee: 200000, status: 'PENDING' },
  })
  vi.mocked(http.get).mockResolvedValue({
    data: { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 },
  })
  show()
  fireEvent.click(screen.getByRole('tab', { name: 'Chuyển nhượng' }))
  fireEvent.change(screen.getByLabelText('Mã gói chuyển'), { target: { value: '12' } })
  fireEvent.change(screen.getByLabelText('Mã hội viên nhận'), { target: { value: '40' } })
  fireEvent.click(screen.getByRole('button', { name: 'Tạo chuyển nhượng' }))
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/membership-transfers', {
      fromMembershipId: 12,
      toMemberId: 40,
    }),
  )
  expect(await screen.findByRole('link', { name: /Thu tiền/ })).toHaveAttribute(
    'href',
    '/hoa-don/88',
  )
})
it('TC-F15.1.1-08b: chặn ngày kết thúc trước ngày bắt đầu', async () => {
  const post = vi.spyOn(http, 'post')
  show()
  fireEvent.change(screen.getByLabelText('Mã gói hội viên'), { target: { value: '12' } })
  fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-24' } })
  fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '2026-12-10' } })
  fireEvent.click(screen.getByRole('button', { name: 'Gửi yêu cầu bảo lưu' }))
  expect(await screen.findByText('Ngày kết thúc phải từ ngày bắt đầu trở đi.')).toBeVisible()
  expect(post).not.toHaveBeenCalled()
})
