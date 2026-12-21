import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { AxiosError } from 'axios'
import { ConfigProvider } from 'antd'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { beginSession } from '../../../auth/session-store'
import { useAuth } from '../../../auth/useAuth'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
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
const sender = { id: 30, memberCode: 'HV000321', fullName: 'Nguyễn An', phone: '0912345678' }
const recipient = { id: 40, memberCode: 'HV000123', fullName: 'Trần Bình', phone: '0987654321' }
const held = {
  id: 12,
  packageId: 912,
  packageName: 'Gói 3 tháng',
  status: 'ACTIVE',
  endDate: '2027-02-15',
  remainingSessions: null,
}
function show(role = 'RECEPTIONIST') {
  vi.mocked(useAuth).mockReturnValue({ user: { role } } as ReturnType<typeof useAuth>)
  return render(
    <MemoryRouter>
      <ConfigProvider theme={{ token: { motion: false } }}>
        {role === 'SUPER_ADMIN' ? (
          <BranchProvider>
            <BranchSwitcher />
            <MembershipChangesPage />
          </BranchProvider>
        ) : (
          <MembershipChangesPage />
        )}
      </ConfigProvider>
    </MemoryRouter>,
  )
}
beforeEach(() => {
  beginSession()
  vi.spyOn(http, 'get').mockImplementation(async (path, config) => {
    const { keyword, memberId } = (config?.params ?? {}) as {
      keyword?: string
      memberId?: number
    }
    switch (path) {
      case '/members':
        return {
          data: {
            content: [sender, recipient].filter(
              ({ memberCode, phone }) => memberCode === keyword || phone === keyword,
            ),
          },
        }
      case '/memberships':
        return { data: memberId === sender.id ? [held] : [] }
      case '/branches':
        return {
          data: [
            { id: 1, code: 'CN01', name: 'Chi nhánh 1', status: 'ACTIVE' },
            { id: 8, code: 'CN02', name: 'Chi nhánh 2', status: 'ACTIVE' },
          ],
        }
      default:
        return {
          data: {
            content: path === '/membership-freezes' ? [freeze] : [],
            page: 0,
            size: 20,
            totalElements: path === '/membership-freezes' ? 1 : 0,
            totalPages: 1,
          },
        }
    }
  })
})

async function chooseMember(label: string, keyword: string, id: number) {
  const searchLabel = `Tìm ${label.toLowerCase()}`
  fireEvent.change(screen.getByRole('textbox', { name: searchLabel }), {
    target: { value: keyword },
  })
  fireEvent.click(screen.getByRole('button', { name: searchLabel }))
  fireEvent.change(await screen.findByRole('combobox', { name: label }), {
    target: { value: String(id) },
  })
}

async function chooseMembership(label: string) {
  await screen.findByRole('option', { name: /Gói 3 tháng · Hết hạn/ })
  fireEvent.change(screen.getByRole('combobox', { name: label }), {
    target: { value: String(held.id) },
  })
}

it('TC-F15.2.1-07d: đang chờ duyệt thì chỉ gửi một POST và giữ bộ lọc hiện tại', async () => {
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
  ['reject', 'Từ chối', 'Yêu cầu sẽ chuyển sang trạng thái Đã từ chối.'],
  ['cancel', 'Hủy yêu cầu', 'Yêu cầu đang chờ sẽ chuyển sang trạng thái Đã hủy.'],
])('TC-F15.2.1-06b: xác nhận %s và hiển thị lỗi API để thử lại', async (action, label, text) => {
  const error = new AxiosError('Conflict')
  Object.assign(error, { response: { status: 409, data: { detail: 'Yêu cầu đã được xử lý.' } } })
  const post = vi.spyOn(http, 'post').mockRejectedValue(error)
  show('BRANCH_MANAGER')
  fireEvent.click(await screen.findByRole('button', { name: label }))
  const dialog = within(await screen.findByRole('dialog'))
  await waitFor(() => {
    expect(dialog.getByText('10/12/2026 – 24/12/2026')).toBeVisible()
    expect(dialog.getByText(text)).toBeVisible()
  })
  fireEvent.click(dialog.getByRole('button', { name: 'Xác nhận' }))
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
it('TC-F15.1.1-01b: lễ tân tìm bằng số điện thoại rồi chọn gói để gửi bảo lưu', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: freeze })
  show()
  await screen.findByText('Nguyễn An')
  expect(screen.queryByRole('button', { name: 'Duyệt' })).not.toBeInTheDocument()
  await chooseMember('Hội viên bảo lưu', sender.phone, sender.id)
  await chooseMembership('Gói bảo lưu')
  expect(http.get).toHaveBeenCalledWith('/memberships', { params: { memberId: sender.id } })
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
it('TC-F15.4.1-01b: chọn người nhận theo mã HV và gửi đúng ID hội viên khi chuyển nhượng', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({
    data: {
      id: 3,
      invoiceId: 88,
      invoiceCode: 'HD000088',
      fee: 200000,
      status: 'PENDING',
      toMemberId: recipient.id,
      toMemberName: recipient.fullName,
    },
  })
  show()
  fireEvent.click(screen.getByRole('tab', { name: 'Chuyển nhượng' }))
  expect(screen.getByRole('button', { name: 'Tạo chuyển nhượng' })).toBeDisabled()
  await chooseMember('Hội viên chuyển', sender.memberCode, sender.id)
  await chooseMembership('Gói chuyển nhượng')
  await chooseMember('Hội viên nhận', recipient.memberCode, recipient.id)
  expect(http.get).toHaveBeenCalledWith('/members', {
    params: { page: 0, size: 20, keyword: 'HV000123', status: 'ACTIVE' },
  })
  expect(screen.getByText(/Chuyển Gói 3 tháng.*cho Trần Bình \(HV000123\)/)).toBeVisible()
  fireEvent.click(screen.getByRole('button', { name: 'Tạo chuyển nhượng' }))
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/membership-transfers', {
      fromMembershipId: 12,
      toMemberId: 40,
    }),
  )
  expect(await screen.findByText(/Người nhận Trần Bình \(HV000123\).*Gói 3 tháng/)).toBeVisible()
  expect(await screen.findByRole('link', { name: /Thu tiền/ })).toHaveAttribute(
    'href',
    '/hoa-don/88',
  )
})
it('TC-F15.1.1-08b: chặn ngày kết thúc trước ngày bắt đầu', async () => {
  const post = vi.spyOn(http, 'post')
  show()
  await chooseMember('Hội viên bảo lưu', sender.memberCode, sender.id)
  await chooseMembership('Gói bảo lưu')
  fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-24' } })
  fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '2026-12-10' } })
  fireEvent.click(screen.getByRole('button', { name: 'Gửi yêu cầu bảo lưu' }))
  expect(await screen.findByText('Ngày kết thúc phải từ ngày bắt đầu trở đi.')).toBeVisible()
  expect(post).not.toHaveBeenCalled()
})

it('TC-F15.6.1-01b: chủ chuỗi lọc bảo lưu theo hội viên và chi nhánh đã chọn', async () => {
  show('SUPER_ADMIN')
  await screen.findByRole('option', { name: 'Chi nhánh 2 (CN02)' })
  fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: '8' },
  })
  await chooseMember('Hội viên để lọc', sender.phone, sender.id)
  fireEvent.change(screen.getByLabelText('Trạng thái'), { target: { value: 'PENDING' } })
  fireEvent.click(screen.getByRole('button', { name: 'Lọc' }))
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/membership-freezes', {
      params: { page: 0, size: 20, memberId: 30, branchId: 8, status: 'PENDING' },
    }),
  )
})

it('TC-F18.4.1-01g: bảo lưu và chuyển nhượng của chủ chuỗi theo chi nhánh trên thanh chung', async () => {
  show('SUPER_ADMIN')
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/membership-freezes', { params: { page: 0, size: 20 } }),
  )
  expect(screen.queryByRole('combobox', { name: 'Lọc chi nhánh' })).not.toBeInTheDocument()

  fireEvent.change(await screen.findByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: '8' },
  })
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/membership-freezes', {
      params: { page: 0, size: 20, branchId: 8 },
    }),
  )
  fireEvent.click(screen.getByRole('tab', { name: 'Chuyển nhượng' }))
  await waitFor(() =>
    expect(http.get).toHaveBeenLastCalledWith('/membership-transfers', {
      params: { page: 0, size: 20, branchId: 8 },
    }),
  )

  fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: '' },
  })
  await waitFor(() =>
    expect(http.get).toHaveBeenLastCalledWith('/membership-transfers', {
      params: { page: 0, size: 20 },
    }),
  )
})

it('TC-F15.2.1-07c: rời màn rồi quay lại vẫn khóa thao tác và nhận kết quả duyệt', async () => {
  let finish = () => {}
  const post = vi.spyOn(http, 'post').mockImplementation(
    () =>
      new Promise((resolve) => {
        finish = () => resolve({ data: { id: 5, status: 'APPROVED' } })
      }),
  )
  const first = show('BRANCH_MANAGER')
  fireEvent.click(await screen.findByRole('button', { name: 'Duyệt' }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  first.unmount()

  show('BRANCH_MANAGER')
  expect(await screen.findByRole('button', { name: 'Duyệt' })).toBeDisabled()
  await act(async () => finish())
  expect(await screen.findByText('Đã cập nhật yêu cầu bảo lưu.')).toBeVisible()
  expect(post).toHaveBeenCalledTimes(1)
})

it('TC-F15.4.1-05b: đổi hội viên chuyển xóa gói cũ và loại chính hội viên đó khỏi người nhận', async () => {
  const post = vi.spyOn(http, 'post')
  show()
  fireEvent.click(screen.getByRole('tab', { name: 'Chuyển nhượng' }))
  await chooseMember('Hội viên chuyển', sender.memberCode, sender.id)
  await chooseMembership('Gói chuyển nhượng')
  await chooseMember('Hội viên nhận', recipient.phone, recipient.id)
  await chooseMember('Hội viên chuyển', recipient.memberCode, recipient.id)
  expect(screen.getByRole('combobox', { name: 'Hội viên nhận' })).toHaveValue('')
  await screen.findByRole('option', { name: 'Không có gói đang sử dụng' })
  expect(screen.getByRole('button', { name: 'Tạo chuyển nhượng' })).toBeDisabled()
  expect(post).not.toHaveBeenCalled()
})
