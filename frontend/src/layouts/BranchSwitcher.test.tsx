import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { beginSession, expireSession, getSessionEpoch, setAccessToken } from '../auth/session-store'
import { useAuth } from '../auth/useAuth'
import { RequireSingleBranch } from '../components/RequireSingleBranch'
import { useSelectedBranch } from '../hooks/useSelectedBranch'
import { http } from '../services/http'
import { BranchProvider } from './BranchProvider'
import { BranchSwitcher } from './BranchSwitcher'

vi.mock('../auth/useAuth')
const first = { id: 1, code: 'CN01', name: 'Bách Khoa', status: 'ACTIVE' }
const second = { id: 2, code: 'CN02', name: 'Cầu Giấy', status: 'INACTIVE' }

function login(id = '21') {
  setAccessToken(`e30.${btoa(JSON.stringify({ sub: id }))}.fixture`, beginSession())
}

function Scope() {
  const { branchId, isChain } = useSelectedBranch()
  return <output aria-label="Phạm vi">{isChain ? 'Toàn chuỗi' : branchId}</output>
}

function show(role = 'SUPER_ADMIN', check = false) {
  vi.mocked(useAuth).mockReturnValue({ user: { role } } as ReturnType<typeof useAuth>)
  return render(
    <BranchProvider>
      <BranchSwitcher />
      <Scope />
      {check && (
        <RequireSingleBranch>
          <p>Nội dung một chi nhánh</p>
        </RequireSingleBranch>
      )}
    </BranchProvider>,
  )
}

beforeEach(() => {
  localStorage.clear()
  login()
  vi.spyOn(http, 'get').mockResolvedValue({ data: [first, second] })
})
afterEach(() => vi.restoreAllMocks())

it('TC-F18.4.1-01a: chủ chuỗi đổi phạm vi và giữ lựa chọn khi tải lại', async () => {
  const initial = show()
  const select = screen.getByRole('combobox', { name: 'Chi nhánh đang xem' })
  expect(select).toHaveValue('')
  await screen.findByRole('option', { name: /CN02.*Ngừng hoạt động/ })
  fireEvent.change(select, { target: { value: '2' } })
  expect(screen.getByLabelText('Phạm vi')).toHaveTextContent('2')
  expect(localStorage.getItem('gym.selectedBranch.21')).toBe('2')
  initial.unmount()
  show()
  await waitFor(() => expect(screen.getByRole('combobox')).toHaveValue('2'))
})

it('TC-F18.4.1-02a: Toàn chuỗi không gắn nội dung của trang cần một chi nhánh', async () => {
  show('SUPER_ADMIN', true)
  expect(
    await screen.findByText('Chọn một chi nhánh trên thanh trên để xem trang này.'),
  ).toBeVisible()
  expect(screen.queryByText('Nội dung một chi nhánh')).not.toBeInTheDocument()
  fireEvent.change(screen.getByRole('combobox'), { target: { value: '1' } })
  expect(await screen.findByText('Nội dung một chi nhánh')).toBeVisible()
})

it('TC-F18.4.1-03a: nhân viên thấy chi nhánh của mình và không có ô chọn', async () => {
  vi.mocked(http.get).mockResolvedValue({ data: [first] })
  show('BRANCH_MANAGER')
  expect(await screen.findByText(/Bách Khoa.*CN01/)).toBeVisible()
  expect(screen.getByLabelText('Phạm vi')).toHaveTextContent('1')
  expect(screen.queryByRole('combobox')).not.toBeInTheDocument()
})

it('TC-F18.4.1-04a: đăng xuất rồi đăng nhập lại xóa lựa chọn cũ', async () => {
  const initial = show()
  await screen.findByRole('option', { name: /CN02/ })
  fireEvent.change(screen.getByRole('combobox'), { target: { value: '2' } })
  act(() => {
    expireSession(getSessionEpoch())
  })
  initial.unmount()
  login()
  show()
  await screen.findByRole('option', { name: /CN02/ })
  await waitFor(() => {
    expect(screen.getByRole('combobox')).toHaveValue('')
    expect(localStorage.getItem('gym.selectedBranch.21')).toBeNull()
  })
})

it('TC-F18.4.1-01b: chi nhánh không còn tồn tại quay về Toàn chuỗi', async () => {
  localStorage.setItem('gym.selectedBranch.21', '99')
  show()
  await screen.findByRole('option', { name: /CN01/ })
  await waitFor(() => {
    expect(screen.getByRole('combobox')).toHaveValue('')
    expect(localStorage.getItem('gym.selectedBranch.21')).toBeNull()
  })
})

it('TC-F18.4.1-01e: lỗi tải giữ lựa chọn đã lưu và chặn nội dung đến khi tải lại', async () => {
  localStorage.setItem('gym.selectedBranch.21', '2')
  vi.mocked(http.get).mockRejectedValueOnce(new Error('Không kết nối được'))
  show('SUPER_ADMIN', true)

  const retry = await screen.findByRole('button', { name: 'Tải lại chi nhánh' })
  expect(screen.getByRole('combobox')).toBeDisabled()
  expect(screen.getByRole('option', { name: 'Không tải được chi nhánh' })).toBeVisible()
  expect(screen.getByLabelText('Phạm vi')).toBeEmptyDOMElement()
  expect(screen.queryByText('Nội dung một chi nhánh')).not.toBeInTheDocument()
  expect(localStorage.getItem('gym.selectedBranch.21')).toBe('2')

  fireEvent.click(retry)
  expect(await screen.findByText('Nội dung một chi nhánh')).toBeVisible()
  expect(screen.getByRole('combobox')).toHaveValue('2')
  expect(screen.getByLabelText('Phạm vi')).toHaveTextContent('2')
})

it('TC-F18.4.1-05a: bộ chọn dùng được ở chiều rộng 360 px với tên chi nhánh dài', async () => {
  vi.mocked(http.get).mockResolvedValue({
    data: [{ ...first, name: 'Chi nhánh Bách Khoa có tên dài trên thanh điều hướng' }],
  })
  const originalWidth = window.innerWidth
  Object.defineProperty(window, 'innerWidth', { configurable: true, value: 360 })
  try {
    show()
    const option = await screen.findByRole('option', { name: /Chi nhánh Bách Khoa có tên dài/ })
    const picker = screen.getByRole('combobox')
    fireEvent.change(picker, { target: { value: option.getAttribute('value') } })
    expect(picker).toHaveValue('1')
    expect(getComputedStyle(picker).width).toBe('100%')
  } finally {
    Object.defineProperty(window, 'innerWidth', { configurable: true, value: originalWidth })
  }
})
