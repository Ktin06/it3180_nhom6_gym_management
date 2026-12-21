import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { ConfigProvider } from 'antd'
import { AxiosError } from 'axios'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { Role } from '../../../auth/roles'
import { useAuth } from '../../../auth/useAuth'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { http } from '../../../services/http'
import { PromotionsPage } from './PromotionsPage'

vi.mock('../../../auth/useAuth')

const percent = {
  id: 7,
  code: 'HE2026',
  type: 'PERCENT',
  value: 10,
  maxDiscount: 150000,
  minAmount: 500000,
  startAt: '2026-12-15T00:00:00Z',
  endAt: '2027-01-15T16:59:33Z',
  usageLimit: 100,
  usedCount: 40,
  remainingUses: 60,
  branchId: 1,
  branchName: 'Bách Khoa',
  status: 'ACTIVE',
  displayStatus: 'RUNNING',
  version: 3,
}
const chain = {
  ...percent,
  id: 8,
  code: 'GIAM50K',
  type: 'FIXED',
  value: 50000,
  maxDiscount: null,
  usageLimit: null,
  remainingUses: null,
  branchId: null,
  branchName: null,
  usedCount: 0,
  status: 'INACTIVE',
  displayStatus: 'INACTIVE',
}

function page<T>(content: T[], number = 0, totalPages = 1, totalElements = content.length) {
  return { content, page: number, size: 20, totalElements, totalPages }
}

function show(role: Role = 'BRANCH_MANAGER') {
  vi.mocked(useAuth).mockReturnValue({ user: { role } } as ReturnType<typeof useAuth>)
  return render(
    <ConfigProvider theme={{ token: { motion: false } }}>
      {role === 'SUPER_ADMIN' ? (
        <BranchProvider>
          <BranchSwitcher />
          <PromotionsPage />
        </BranchProvider>
      ) : (
        <PromotionsPage />
      )}
    </ConfigProvider>,
  )
}

function problem(status: number, detail: string) {
  return Object.assign(new AxiosError('Request failed'), { response: { status, data: { detail } } })
}

beforeEach(() => {
  vi.spyOn(http, 'get').mockImplementation(async (path) => {
    if (path === '/branches') {
      return {
        data: [
          { id: 1, code: 'CN01', name: 'Bách Khoa', status: 'ACTIVE' },
          { id: 2, code: 'CN02', name: 'Đã ngừng', status: 'INACTIVE' },
        ],
      }
    }
    if (path === '/promotions/7') return { data: percent }
    if (path === '/promotions/8') return { data: chain }
    return { data: page([percent, chain]) }
  })
})

afterEach(() => vi.restoreAllMocks())

async function openCreate() {
  fireEvent.click(await screen.findByRole('button', { name: 'Tạo mã' }))
  return within(await screen.findByRole('dialog', { name: 'Tạo mã giảm giá' }))
}

async function openEdit(code = 'HE2026') {
  const row = await screen.findByRole('row', { name: new RegExp(code) })
  fireEvent.click(within(row).getByRole('button', { name: 'Sửa' }))
  const dialog = within(await screen.findByRole('dialog', { name: /Sửa mã/ }))
  await dialog.findByLabelText('Loại giảm')
  return dialog
}

function fill(form: ReturnType<typeof within>, fields: Record<string, string>) {
  for (const [label, value] of Object.entries(fields)) {
    fireEvent.change(form.getByLabelText(label), { target: { value } })
  }
}

function save(form: ReturnType<typeof within>) {
  fireEvent.click(form.getByRole('button', { name: 'Lưu mã' }))
}

const validDates = {
  'Bắt đầu': '2026-12-15T07:00',
  'Kết thúc': '2027-01-15T23:59',
}

it('TC-F14.1.1-01b: tạo mã phần trăm với thời gian giờ Việt Nam và lấy kết quả từ API', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: percent })
  show()
  const form = await openCreate()
  fill(form, {
    'Mã giảm giá': ' he2026 ',
    'Mức giảm (%)': '10',
    'Mức giảm tối đa (đ)': '150000',
    'Giá trị hóa đơn tối thiểu (đ)': '500000',
    ...validDates,
    'Số lượt tối đa': '100',
  })
  expect(form.queryByLabelText('Chi nhánh')).not.toBeInTheDocument()
  save(form)
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/promotions', {
      code: 'HE2026',
      type: 'PERCENT',
      value: 10,
      maxDiscount: 150000,
      minAmount: 500000,
      startAt: '2026-12-15T07:00:00+07:00',
      endAt: '2027-01-15T23:59:00+07:00',
      usageLimit: 100,
    }),
  )
  expect(await screen.findByText('Đã tạo mã HE2026.')).toBeInTheDocument()
})

it('TC-F14.1.1-02b: đổi sang giảm tiền cố định ẩn mức giảm tối đa và bỏ giới hạn lượt', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: chain })
  show()
  const form = await openCreate()
  fill(form, { 'Mức giảm tối đa (đ)': '150000', 'Loại giảm': 'FIXED' })
  expect(form.queryByLabelText('Mức giảm tối đa (đ)')).not.toBeInTheDocument()
  fill(form, { 'Mã giảm giá': 'GIAM50K', 'Mức giảm (đ)': '50000', ...validDates })
  save(form)
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith(
      '/promotions',
      expect.objectContaining({
        type: 'FIXED',
        value: 50000,
        maxDiscount: null,
        minAmount: null,
        usageLimit: null,
      }),
    ),
  )
})

it('TC-F14.1.1-08b: chủ chuỗi có thể tạo mã cho một chi nhánh hoặc toàn chuỗi', async () => {
  const post = vi.spyOn(http, 'post').mockResolvedValue({ data: percent })
  show('SUPER_ADMIN')
  let form = await openCreate()
  expect(form.getByLabelText('Chi nhánh')).toHaveValue('')
  expect(form.getByRole('option', { name: 'Toàn chuỗi' })).toBeInTheDocument()
  await form.findByRole('option', { name: 'Bách Khoa (CN01)' })
  expect(form.queryByRole('option', { name: 'Đã ngừng (CN02)' })).not.toBeInTheDocument()
  fill(form, { 'Mã giảm giá': 'MOTCN', 'Mức giảm (%)': '10', ...validDates, 'Chi nhánh': '1' })
  save(form)
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/promotions', expect.objectContaining({ branchId: 1 })),
  )
  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  form = await openCreate()
  fill(form, { 'Mã giảm giá': 'TOANCHUOI', 'Mức giảm (%)': '10', ...validDates })
  save(form)
  await waitFor(() =>
    expect(post).toHaveBeenCalledWith('/promotions', expect.objectContaining({ branchId: null })),
  )
})

it('TC-F14.1.1-03b: mã trùng hiện nguyên văn thông báo tiếng Việt và giữ dữ liệu form', async () => {
  vi.spyOn(http, 'post').mockRejectedValue(problem(409, 'Mã khuyến mãi đã tồn tại.'))
  show()
  const form = await openCreate()
  fill(form, { 'Mã giảm giá': 'HE2026', 'Mức giảm (%)': '10', ...validDates })
  save(form)
  expect(await form.findByText('Mã khuyến mãi đã tồn tại.')).toBeInTheDocument()
  expect(form.getByLabelText('Mã giảm giá')).toHaveValue('HE2026')
  expect(form.getByRole('button', { name: 'Lưu mã' })).toBeEnabled()
})

it('TC-F14.1.1-06b: không gửi yêu cầu khi hai mốc thời gian bị đảo', async () => {
  const post = vi.spyOn(http, 'post')
  show()
  const form = await openCreate()
  fill(form, {
    'Mã giảm giá': 'HE2026',
    'Mức giảm (%)': '10',
    'Bắt đầu': validDates['Kết thúc'],
    'Kết thúc': validDates['Bắt đầu'],
  })
  save(form)
  expect(
    await form.findByText('Thời điểm kết thúc phải sau thời điểm bắt đầu.'),
  ).toBeInTheDocument()
  expect(post).not.toHaveBeenCalled()
})

it('TC-F14.2.1-03b, TC-F14.2.1-08b: giữ mức giảm và thời điểm chính xác khi sửa mã đã có lượt dùng', async () => {
  const expired = {
    ...percent,
    displayStatus: 'EXPIRED',
    endAt: '2026-12-01T15:59:33.345Z',
    startAt: '2026-11-01T00:00:09Z',
  }
  vi.mocked(http.get).mockImplementation(async (path) => ({
    data: path === '/promotions/7' ? expired : page([expired]),
  }))
  const put = vi.spyOn(http, 'put').mockResolvedValue({ data: expired })
  show()
  const form = await openEdit()
  for (const label of [
    'Loại giảm',
    'Mức giảm (%)',
    'Mức giảm tối đa (đ)',
    'Giá trị hóa đơn tối thiểu (đ)',
  ]) {
    expect(form.getByLabelText(label)).toBeDisabled()
  }
  expect(form.queryByLabelText('Chi nhánh')).not.toBeInTheDocument()
  fill(form, { 'Số lượt tối đa': '150' })
  save(form)
  await waitFor(() =>
    expect(put).toHaveBeenCalledWith('/promotions/7', {
      type: 'PERCENT',
      value: 10,
      maxDiscount: 150000,
      minAmount: 500000,
      startAt: expired.startAt,
      endAt: expired.endAt,
      usageLimit: 150,
      version: 3,
    }),
  )
})

it('TC-F14.2.1-06b: xung đột khóa lưu cho tới khi tải lại bản mới của mã', async () => {
  const message = 'Mã khuyến mãi vừa được cập nhật bởi thao tác khác. Vui lòng tải lại.'
  const put = vi
    .spyOn(http, 'put')
    .mockRejectedValueOnce(problem(409, message))
    .mockResolvedValue({ data: percent })
  show()
  const form = await openEdit()
  fill(form, { 'Số lượt tối đa': '150' })
  save(form)
  expect(await form.findByText(message)).toBeInTheDocument()
  expect(form.getByRole('button', { name: 'Lưu mã' })).toBeDisabled()
  vi.mocked(http.get).mockImplementation(async (path) => ({
    data: path === '/promotions/7' ? { ...percent, usageLimit: 180, version: 4 } : page([percent]),
  }))
  fireEvent.click(form.getByRole('button', { name: 'Tải lại mã' }))
  expect(await form.findByLabelText('Số lượt tối đa')).toHaveValue(180)
  save(form)
  await waitFor(() =>
    expect(put).toHaveBeenLastCalledWith(
      '/promotions/7',
      expect.objectContaining({
        usageLimit: 180,
        version: 4,
      }),
    ),
  )
})

it('TC-F14.2.1-02b: giữ form và hiện lỗi 422 khi giới hạn lượt quá thấp', async () => {
  const message = 'Số lượt tối đa không được nhỏ hơn số lượt đã dùng (40).'
  const put = vi.spyOn(http, 'put').mockRejectedValue(problem(422, message))
  show()
  const form = await openEdit()
  fill(form, { 'Số lượt tối đa': '39' })
  save(form)
  expect(await form.findByText(message)).toBeInTheDocument()
  expect(put).toHaveBeenCalledWith('/promotions/7', expect.objectContaining({ usageLimit: 39 }))
  expect(form.getByLabelText('Số lượt tối đa')).toHaveValue(39)
  expect(form.getByRole('button', { name: 'Lưu mã' })).toBeEnabled()
})

it('TC-F14.2.1-04c: ngừng và mở lại sau xác nhận, dựa vào trạng thái lưu trên server', async () => {
  let stored = { ...percent, displayStatus: 'EXPIRED' }
  vi.mocked(http.get).mockImplementation(async () => ({ data: page([stored]) }))
  const put = vi.spyOn(http, 'put').mockImplementation(async (path) => {
    const inactive = path.endsWith('/deactivate')
    stored = {
      ...stored,
      status: inactive ? 'INACTIVE' : 'ACTIVE',
      displayStatus: inactive ? 'INACTIVE' : 'EXPIRED',
    }
    return { data: stored }
  })
  show()
  fireEvent.click(await screen.findByRole('button', { name: 'Ngừng' }))
  expect(put).not.toHaveBeenCalled()
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  await waitFor(() => expect(put).toHaveBeenCalledWith('/promotions/7/deactivate'))
  fireEvent.click(await screen.findByRole('button', { name: 'Mở lại' }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  await waitFor(() => expect(put).toHaveBeenCalledWith('/promotions/7/activate'))
})

it('TC-F14.2.1-05b: quản lý chỉ xem mã toàn chuỗi, chủ chuỗi có thể sửa và mở lại', async () => {
  const manager = show()
  let row = await screen.findByRole('row', { name: /GIAM50K/ })
  expect(within(row).queryByRole('button')).not.toBeInTheDocument()
  expect(within(row).getByText('Toàn chuỗi')).toBeInTheDocument()
  manager.unmount()
  show('SUPER_ADMIN')
  row = await screen.findByRole('row', { name: /GIAM50K/ })
  expect(within(row).getByRole('button', { name: 'Sửa' })).toBeEnabled()
  expect(within(row).getByRole('button', { name: 'Mở lại' })).toBeEnabled()
})

it('TC-F14.3.1-02d, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng thái API và lọc mã trong chi nhánh đã chọn', async () => {
  const all = [
    percent,
    chain,
    { ...percent, id: 9, code: 'SAPMO', displayStatus: 'SCHEDULED' },
    { ...percent, id: 10, code: 'HETHAN', displayStatus: 'EXPIRED' },
    { ...percent, id: 11, code: 'HETLUOT', displayStatus: 'USED_UP' },
  ]
  vi.mocked(http.get).mockImplementation(async (path, config) => {
    const query = config?.params as { q?: string; status?: string } | undefined
    if (path === '/branches') {
      return { data: [{ id: 1, code: 'CN01', name: 'Bách Khoa', status: 'ACTIVE' }] }
    }
    return { data: page(query?.q ? [percent] : all) }
  })
  show('SUPER_ADMIN')
  const row = await screen.findByRole('row', { name: /HE2026/ })
  expect(within(row).getByText(/15\/12\/2026.*07:00/)).toBeInTheDocument()
  expect(within(row).getByText(/40\s*\/\s*100/)).toBeInTheDocument()
  expect(within(row).getByText('Còn 60 lượt')).toBeInTheDocument()
  const table = within(screen.getByRole('table'))
  for (const status of ['Đang chạy', 'Chưa bắt đầu', 'Hết hạn', 'Hết lượt', 'Đã ngừng']) {
    expect(table.getByText(status)).toBeInTheDocument()
  }
  await screen.findByRole('option', { name: 'Bách Khoa (CN01)' })
  fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: '1' },
  })
  fill(within(document.body), {
    'Tìm theo mã': ' he ',
    'Tình trạng': 'RUNNING',
  })
  fireEvent.click(screen.getByRole('button', { name: 'Lọc' }))
  await waitFor(() =>
    expect(http.get).toHaveBeenLastCalledWith('/promotions', {
      params: { q: 'he', status: 'RUNNING', branchId: 1, page: 0, size: 20 },
    }),
  )
  await waitFor(() => expect(screen.queryByText('GIAM50K')).not.toBeInTheDocument())
})

it('TC-F14.3.1-01b: lỗi tải danh sách hiện tiếng Việt và có thể thử lại', async () => {
  vi.mocked(http.get).mockRejectedValueOnce(problem(503, 'Tạm thời chưa tải được mã khuyến mãi.'))
  show()
  expect(await screen.findByText('Tạm thời chưa tải được mã khuyến mãi.')).toBeInTheDocument()
  fireEvent.click(screen.getByRole('button', { name: 'Thử lại' }))
  expect(await screen.findByRole('row', { name: /HE2026/ })).toBeInTheDocument()
})

it('TC-F14.3.1-02c: giữ bộ lọc và về trang hợp lệ khi ngừng mã cuối trang', async () => {
  const other = { ...percent, id: 9, code: 'CONLAI' }
  let deactivated = false
  vi.mocked(http.get).mockImplementation(async (_path, config) => {
    const query = config?.params as { page: number }
    return {
      data: page(
        query.page === 0 ? [other] : deactivated ? [] : [percent],
        query.page,
        deactivated ? 1 : 2,
        deactivated ? 20 : 21,
      ),
    }
  })
  vi.spyOn(http, 'put').mockImplementation(async () => {
    deactivated = true
    return { data: { ...percent, status: 'INACTIVE', displayStatus: 'INACTIVE' } }
  })
  show()
  fill(within(document.body), { 'Tình trạng': 'RUNNING' })
  fireEvent.click(screen.getByRole('button', { name: 'Lọc' }))
  await screen.findByRole('row', { name: /CONLAI/ })
  fireEvent.click(screen.getByTitle('2'))
  const row = await screen.findByRole('row', { name: /HE2026/ })
  fireEvent.click(within(row).getByRole('button', { name: 'Ngừng' }))
  fireEvent.click(
    within(await screen.findByRole('dialog')).getByRole('button', { name: 'Xác nhận' }),
  )
  expect(await screen.findByRole('row', { name: /CONLAI/ })).toBeInTheDocument()
  expect(http.get).toHaveBeenLastCalledWith('/promotions', {
    params: { page: 0, size: 20, status: 'RUNNING' },
  })
})
