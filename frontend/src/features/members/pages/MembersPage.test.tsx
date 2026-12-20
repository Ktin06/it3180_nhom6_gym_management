import { App } from 'antd'
import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import { BranchContext } from '../../../hooks/useSelectedBranch'
import { createMockMembersApi } from '../api/mock-members'
import { MembersPage } from './MembersPage'
import type { MemberDetail } from '../types/member'

describe('danh sách hội viên', () => {
  it('TC-F2.3.1-01l, TC-F2.4.1-01f: giữ trang khi sửa và về trang đầu khi thêm hồ sơ', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    const list = vi.spyOn(api, 'list')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    await screen.findByText('HV000030')
    await user.click(screen.getByTitle('2'))
    const edit = await screen.findByRole('button', { name: 'Sửa HV000010' })
    await user.click(edit)
    await screen.findByRole('dialog')
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }))
    await waitFor(() => expect(list).toHaveBeenCalledTimes(3))
    expect(list).toHaveBeenLastCalledWith({ page: 1, size: 20, keyword: undefined })
    await screen.findByText('HV000010')

    await user.click(screen.getByRole('button', { name: /Thêm hội viên/ }))
    fireEvent.change(screen.getByLabelText('Họ và tên'), { target: { value: 'Hồ sơ trang đầu' } })
    fireEvent.change(screen.getByLabelText('Số điện thoại'), { target: { value: '0912009999' } })
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }))
    await screen.findByText('Hồ sơ trang đầu')
    expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, keyword: undefined })
  })

  it('TC-F2.3.1-01m: giữ bộ lọc và lùi về trang cuối khi số hội viên giảm từ 21 xuống 20', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    for (const id of [2, 3, 4, 5]) {
      const { fullName, phone, gender, dob } = await api.detail(id)
      await api.update(id, { fullName, phone, gender, dob, status: 'INACTIVE' })
    }
    const list = vi.spyOn(api, 'list')
    const update = vi.spyOn(api, 'update')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )

    await screen.findByText('HV000030')
    fireEvent.change(screen.getByLabelText('Tìm hội viên'), { target: { value: '090000' } })
    await user.click(screen.getByRole('combobox', { name: 'Trạng thái' }))
    await user.click(await screen.findByTitle('Đang hoạt động'))
    await screen.findByText('21 hội viên')
    await user.click(screen.getByTitle('2'))
    await user.click(await screen.findByRole('button', { name: 'Sửa HV000006' }))

    const dialog = within(await screen.findByRole('dialog'))
    const statusInput = dialog.getByRole('combobox', { name: 'Trạng thái' })
    await user.click(statusInput)
    const statusList = document.getElementById(statusInput.getAttribute('aria-controls') ?? '')
    const statusDropdown = statusList?.closest<HTMLElement>('.ant-select-dropdown')
    if (!statusDropdown) throw new Error('Không tìm thấy danh sách trạng thái của hồ sơ')
    await user.click(within(statusDropdown).getByTitle('Ngừng hoạt động'))
    await user.click(dialog.getByRole('button', { name: 'Lưu hồ sơ' }))

    await waitFor(() =>
      expect(update).toHaveBeenCalledWith(6, expect.objectContaining({ status: 'INACTIVE' })),
    )
    expect(await screen.findByText('HV000030')).toBeInTheDocument()
    expect(screen.getByText('20 hội viên')).toBeInTheDocument()
    expect(screen.queryByText('HV000006')).not.toBeInTheDocument()
    expect(screen.queryByText('Không có hội viên phù hợp.')).not.toBeInTheDocument()
    expect(list.mock.calls.slice(-2)).toEqual([
      [{ page: 1, size: 20, keyword: '090000', status: 'ACTIVE' }],
      [{ page: 0, size: 20, keyword: '090000', status: 'ACTIVE' }],
    ])
  })

  it('giữ form thêm mới khi phản hồi tải hồ sơ sửa cũ đến muộn', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    const oldMember = await api.detail(30)
    let completeDetail!: (member: MemberDetail) => void
    const detail = vi.spyOn(api, 'detail').mockImplementationOnce(
      () =>
        new Promise<MemberDetail>((resolve) => {
          completeDetail = resolve
        }),
    )
    const create = vi.spyOn(api, 'create')
    const update = vi.spyOn(api, 'update')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    await screen.findByText('HV000030')
    await user.click(screen.getByRole('button', { name: 'Sửa HV000030' }))
    expect(detail).toHaveBeenCalledWith(30)
    await user.click(screen.getByRole('button', { name: /Thêm hội viên/ }))
    await user.click(screen.getByLabelText('Họ và tên'))
    await user.paste('Hồ sơ mới')
    await user.click(screen.getByLabelText('Số điện thoại'))
    await user.paste('0912009999')

    await act(async () => completeDetail(oldMember))

    expect(screen.getByRole('dialog').querySelector('.ant-modal-title')).toHaveTextContent(
      'Thêm hội viên',
    )
    expect(screen.getByLabelText('Họ và tên')).toHaveValue('Hồ sơ mới')
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }))
    await waitFor(() =>
      expect(create).toHaveBeenCalledWith({
        fullName: 'Hồ sơ mới',
        phone: '0912009999',
        gender: null,
        dob: null,
      }),
    )
    expect(update).not.toHaveBeenCalled()
  })

  it('thử lại đúng hồ sơ cần sửa sau lỗi tải chi tiết, không chỉ tải lại danh sách', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    const member = await api.detail(30)
    const detail = vi
      .spyOn(api, 'detail')
      .mockRejectedValueOnce(new Error('Không tải được hồ sơ cần sửa'))
      .mockResolvedValueOnce(member)
    const list = vi.spyOn(api, 'list')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    await screen.findByText('HV000030')
    await user.click(screen.getByRole('button', { name: 'Sửa HV000030' }))
    await screen.findByText('Không tải được hồ sơ cần sửa')

    await user.click(screen.getByRole('button', { name: 'Thử lại' }))

    await waitFor(() => expect(detail).toHaveBeenCalledTimes(2))
    expect(detail).toHaveBeenLastCalledWith(30)
    expect(list).toHaveBeenCalledTimes(1)
    const dialog = await screen.findByRole('dialog')
    expect(dialog.querySelector('.ant-modal-title')).toHaveTextContent('Sửa hồ sơ HV000030')
    expect(screen.getByLabelText('Họ và tên')).toHaveValue(member.fullName)
    expect(screen.queryByText('Không tải được hồ sơ cần sửa')).not.toBeInTheDocument()
  })

  it('TC-F2.3.1-01j: đổi trang gọi API từ 0, tìm kiếm mới trở về trang đầu và có thể xóa tìm kiếm', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    const list = vi.spyOn(api, 'list')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    expect(await screen.findByText('HV000030')).toBeInTheDocument()
    await user.click(screen.getByTitle('2'))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({ page: 1, size: 20, keyword: undefined }),
    )
    await user.type(screen.getByLabelText('Tìm hội viên'), 'HV000001')
    await user.click(screen.getByRole('button', { name: /Tìm$/ }))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, keyword: 'HV000001' }),
    )
    expect(await screen.findByText('HV000001')).toBeInTheDocument()
    expect(screen.queryByText('HV000030')).not.toBeInTheDocument()
    await user.click(screen.getByLabelText('Tìm hội viên'))
    await user.keyboard('{Control>}a{/Control}{Backspace}{Enter}')
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, keyword: undefined }),
    )
    expect(await screen.findByText('HV000030')).toBeInTheDocument()
  })

  it('TC-F2.3.1-01k: áp dụng từ khóa đang nhập khi đổi trạng thái hoặc tải lại', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    const list = vi.spyOn(api, 'list')
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    await screen.findByText('HV000030')
    await user.click(screen.getByTitle('2'))
    await screen.findByText('HV000010')
    await user.click(screen.getByLabelText('Tìm hội viên'))
    await user.paste('0900')
    await user.click(screen.getByLabelText('Trạng thái'))
    await user.click(await screen.findByTitle('Đang hoạt động'))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({
        page: 0,
        size: 20,
        keyword: '0900',
        status: 'ACTIVE',
      }),
    )
    await user.click(screen.getByLabelText('Tìm hội viên'))
    await user.clear(screen.getByLabelText('Tìm hội viên'))
    await user.paste('Nguyễn')
    await user.click(screen.getByRole('button', { name: /Tải lại/ }))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({
        page: 0,
        size: 20,
        keyword: 'Nguyễn',
        status: 'ACTIVE',
      }),
    )
  })

  it('không báo rỗng khi request đang tải, chỉ báo rỗng sau response rỗng', async () => {
    const api = createMockMembersApi()
    let finish!: (data: Awaited<ReturnType<typeof api.list>>) => void
    vi.spyOn(api, 'list').mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          finish = resolve
        }),
    )
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    expect(screen.getByText('Đang tải hội viên…')).toBeInTheDocument()
    expect(screen.queryByText('Không có hội viên phù hợp.')).not.toBeInTheDocument()
    await act(async () =>
      finish({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }),
    )
    expect(await screen.findByText('Không có hội viên phù hợp.')).toBeInTheDocument()
    expect(screen.queryByText('Đang tải hội viên…')).not.toBeInTheDocument()
  })

  it('hiển thị lỗi tải dữ liệu và cho thử lại', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    vi.spyOn(api, 'list').mockRejectedValueOnce(new Error('Mất kết nối máy chủ'))
    render(
      <App>
        <MembersPage api={api} />
      </App>,
    )
    expect(await screen.findByText('Mất kết nối máy chủ')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    expect(await screen.findByText('HV000030')).toBeInTheDocument()
    expect(screen.queryByText('Mất kết nối máy chủ')).not.toBeInTheDocument()
  })

  it('TC-F2.2.1-01b: chỉ tạo tài khoản cho hồ sơ ACTIVE chưa có email và giữ đúng thao tác khi thử lại', async () => {
    const user = userEvent.setup()
    const api = createMockMembersApi()
    await api.createAccount(28, { email: 'da-co@example.com' })
    const list = vi.spyOn(api, 'list')
    const createAccount = vi.spyOn(api, 'createAccount')
    const detail = vi.spyOn(api, 'detail').mockRejectedValueOnce(new Error('Không tải được hồ sơ'))

    render(
      <AuthContext.Provider
        value={{
          status: 'authenticated',
          user: { role: 'RECEPTIONIST', email: 'receptionist@example.com' },
          sessionError: null,
          login: vi.fn(),
          register: vi.fn(),
          logout: vi.fn(),
          retrySession: vi.fn(),
          completePasswordChange: vi.fn(),
        }}
      >
        <App>
          <MembersPage api={api} />
        </App>
      </AuthContext.Provider>,
    )

    expect(await screen.findByText('HV000030')).toBeInTheDocument()
    expect(screen.getByText('da-co@example.com')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Tạo tài khoản HV000028' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Tạo tài khoản HV000029' })).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Tạo tài khoản HV000030' }))
    await screen.findByText('Không tải được hồ sơ')
    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    const emailInput = await screen.findByLabelText('Email đăng nhập')
    expect(detail).toHaveBeenNthCalledWith(1, 30)
    expect(detail).toHaveBeenNthCalledWith(2, 30)
    fireEvent.change(emailInput, { target: { value: 'hv30@example.com' } })
    await user.click(screen.getByRole('button', { name: 'Xác nhận tạo tài khoản' }))

    await waitFor(() =>
      expect(createAccount).toHaveBeenCalledWith(30, { email: 'hv30@example.com' }),
    )
    expect(
      await screen.findByText('Đã gửi email đặt mật khẩu tới hv30@example.com.'),
    ).toBeInTheDocument()
    await waitFor(() => expect(list).toHaveBeenCalledTimes(2))
  })

  it('TC-F18.5.1-03d: chủ chuỗi chọn CN01, CN02 hoặc Toàn chuỗi ở ô chung thì gửi đúng branchId khi tải hội viên', async () => {
    const list = vi.fn().mockResolvedValue({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    })
    const api = createMockMembersApi()
    api.list = list

    const renderWithBranch = (branchId: number | null) => (
      <AuthContext.Provider
        value={{
          user: { id: 1, email: 'owner@gym.vn', role: 'SUPER_ADMIN', mustChangePassword: false },
          loading: false,
          sessionError: null,
          login: vi.fn(),
          register: vi.fn(),
          logout: vi.fn(),
          retrySession: vi.fn(),
          completePasswordChange: vi.fn(),
        }}
      >
        <BranchContext.Provider
          value={{
            branchId,
            branches: [],
            owner: true,
            isChain: branchId === null,
            loading: false,
            needsSingleBranch: () => false,
            selectBranch: vi.fn(),
            reload: vi.fn(),
          }}
        >
          <App>
            <MembersPage api={api} />
          </App>
        </BranchContext.Provider>
      </AuthContext.Provider>
    )

    const view = render(renderWithBranch(null))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, branchId: undefined }),
    )

    view.rerender(renderWithBranch(2))
    await waitFor(() => expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, branchId: 2 }))

    view.rerender(renderWithBranch(1))
    await waitFor(() => expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, branchId: 1 }))

    view.rerender(renderWithBranch(null))
    await waitFor(() =>
      expect(list).toHaveBeenLastCalledWith({ page: 0, size: 20, branchId: undefined }),
    )
  })
})
