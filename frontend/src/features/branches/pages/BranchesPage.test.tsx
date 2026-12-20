import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { ConfigProvider } from 'antd'
import { AxiosError } from 'axios'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { useAuth } from '../../../auth/useAuth'
import { http } from '../../../services/http'
import { BranchesPage } from './BranchesPage'

vi.mock('../../../auth/useAuth')
const first = {
  id: 1,
  code: 'CN01',
  name: 'Bách Khoa',
  address: null,
  phone: null,
  capacity: 200,
  status: 'ACTIVE',
  isDefault: true,
  openTime: '05:30',
  closeTime: '22:00',
}
const second = { ...first, id: 2, code: 'CN02', name: 'Cầu Giấy', isDefault: false }
function show() {
  vi.mocked(useAuth).mockReturnValue({ user: { role: 'SUPER_ADMIN' } } as ReturnType<
    typeof useAuth
  >)
  render(
    <ConfigProvider theme={{ token: { motion: false } }}>
      <BranchesPage />
    </ConfigProvider>,
  )
}
beforeEach(() => {
  vi.spyOn(http, 'get').mockImplementation(async (path) => {
    if (path === '/branches/2') return { data: second }
    if (path === '/branches/2/open-items')
      return {
        data: {
          branchId: 2,
          activeStaff: 3,
          openMemberships: 4,
          upcomingClassSessions: 5,
          upcomingPtSessions: 6,
          pendingInvoices: 7,
        },
      }
    return { data: [first, second] }
  })
})
afterEach(() => vi.restoreAllMocks())

it('TC-F18.1.1-01b: danh sách chi nhánh có bộ lọc và nhãn Mặc định', async () => {
  show()
  const row = await screen.findByRole('row', { name: /CN01/ })
  expect(within(row).getByText('Mặc định')).toBeVisible()
  expect(within(row).queryByRole('button', { name: 'Ngừng' })).not.toBeInTheDocument()
  fireEvent.change(screen.getByRole('combobox', { name: 'Trạng thái' }), {
    target: { value: 'INACTIVE' },
  })
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/branches', { params: { status: 'INACTIVE' } }),
  )
})

it('TC-F18.2.1-01b: thêm chi nhánh và hiển thị lỗi theo trường', async () => {
  const error = Object.assign(new AxiosError(), {
    response: {
      status: 400,
      data: { detail: 'Dữ liệu không hợp lệ.', errors: { phone: 'Số điện thoại chưa hợp lệ.' } },
    },
  })
  const post = vi
    .spyOn(http, 'post')
    .mockRejectedValueOnce(error)
    .mockResolvedValue({ data: second })
  show()
  fireEvent.click(screen.getByRole('button', { name: 'Thêm chi nhánh' }))
  const form = within(await screen.findByRole('dialog'))
  for (const [label, value] of Object.entries({
    'Mã chi nhánh': 'cn02',
    'Tên chi nhánh': 'Cầu Giấy',
    'Giờ mở cửa': '06:00',
    'Giờ đóng cửa': '22:00',
  }))
    fireEvent.change(form.getByLabelText(label), { target: { value } })
  fireEvent.click(form.getByRole('button', { name: 'Lưu' }))
  expect(await form.findByText('Số điện thoại chưa hợp lệ.')).toBeInTheDocument()
  fireEvent.click(form.getByRole('button', { name: 'Lưu' }))
  await waitFor(() =>
    expect(post).toHaveBeenLastCalledWith('/branches', {
      code: 'CN02',
      name: 'Cầu Giấy',
      address: null,
      phone: null,
      capacity: null,
      openTime: '06:00',
      closeTime: '22:00',
    }),
  )
})

it('TC-F18.2.1-04b: sửa từ chi tiết và không gửi mã chi nhánh', async () => {
  const put = vi.spyOn(http, 'put').mockResolvedValue({ data: second })
  show()
  fireEvent.click(
    within(await screen.findByRole('row', { name: /CN02/ })).getByRole('button', { name: 'Sửa' }),
  )
  const form = within(await screen.findByRole('dialog'))
  expect(await form.findByLabelText('Mã chi nhánh')).toHaveAttribute('readonly')
  fireEvent.change(form.getByLabelText('Tên chi nhánh'), { target: { value: 'Cầu Giấy mới' } })
  fireEvent.click(form.getByRole('button', { name: 'Lưu' }))
  await waitFor(() =>
    expect(put).toHaveBeenCalledWith('/branches/2', {
      name: 'Cầu Giấy mới',
      address: null,
      phone: null,
      capacity: 200,
      openTime: '05:30',
      closeTime: '22:00',
    }),
  )
})

it('TC-F18.3.1-01b: hiện năm mục việc dở rồi mới xác nhận ngừng', async () => {
  const put = vi.spyOn(http, 'put').mockResolvedValue({ data: { ...second, status: 'INACTIVE' } })
  show()
  fireEvent.click(
    within(await screen.findByRole('row', { name: /CN02/ })).getByRole('button', { name: 'Ngừng' }),
  )
  const dialog = within(await screen.findByRole('dialog'))
  await dialog.findByText('Nhân viên đang hoạt động')
  for (const count of ['3', '4', '5', '6', '7']) expect(dialog.getByText(count)).toBeInTheDocument()
  expect(put).not.toHaveBeenCalled()
  fireEvent.click(dialog.getByRole('button', { name: 'Xác nhận ngừng' }))
  await waitFor(() => expect(put).toHaveBeenCalledWith('/branches/2/deactivate'))
})

it('TC-F18.3.1-05b: chủ chuỗi có thể mở lại chi nhánh đã ngừng', async () => {
  vi.mocked(http.get).mockResolvedValue({ data: [{ ...second, status: 'INACTIVE' }] })
  const put = vi.spyOn(http, 'put').mockResolvedValue({ data: second })
  show()
  fireEvent.click(await screen.findByRole('button', { name: 'Mở lại' }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận mở lại' }),
  )
  await waitFor(() => expect(put).toHaveBeenCalledWith('/branches/2/activate'))
})

it('TC-F18.2.1-03b: giờ đóng sớm hơn hoặc bằng giờ mở thì báo lỗi ngay ở ô giờ đóng', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: second })
  show()
  fireEvent.click(await screen.findByRole('button', { name: 'Thêm chi nhánh' }))
  const form = within(await screen.findByRole('dialog'))
  fireEvent.change(form.getByLabelText('Mã chi nhánh'), { target: { value: 'CN03' } })
  fireEvent.change(form.getByLabelText('Tên chi nhánh'), { target: { value: 'Đống Đa' } })
  fireEvent.change(form.getByLabelText('Giờ mở cửa'), { target: { value: '22:00' } })
  fireEvent.change(form.getByLabelText('Giờ đóng cửa'), { target: { value: '06:00' } })
  fireEvent.click(form.getByRole('button', { name: 'Lưu' }))

  expect(await form.findByText('Giờ đóng cửa phải sau giờ mở cửa.')).toBeInTheDocument()
  expect(post).not.toHaveBeenCalled()
})

it('TC-F18.3.1-01c: ngừng chi nhánh không còn việc dở (mọi số bằng 0) thì ẩn bảng việc dở', async () => {
  vi.mocked(http.get).mockImplementation(async (url) => {
    if (url === '/branches') return { data: [second] }
    if (url === '/branches/2/open-items') {
      return {
        data: {
          branchId: 2,
          activeStaff: 0,
          openMemberships: 0,
          upcomingClassSessions: 0,
          upcomingPtSessions: 0,
          pendingInvoices: 0,
        },
      }
    }
    return { data: second }
  })
  show()
  fireEvent.click(
    within(await screen.findByRole('row', { name: /CN02/ })).getByRole('button', { name: 'Ngừng' }),
  )
  const dialog = within(await screen.findByRole('dialog'))
  await waitFor(() =>
    expect(dialog.getByRole('button', { name: 'Xác nhận ngừng' })).not.toBeDisabled(),
  )
  expect(dialog.queryByText('Nhân viên đang hoạt động')).not.toBeInTheDocument()
})
