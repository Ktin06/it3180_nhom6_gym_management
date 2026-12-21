import { App, Grid } from 'antd'
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { menuForRole } from '../../../layouts/staff-menu'
import { canOpen } from '../../../routes/route-access'
import { branchesApi } from '../../branches/api/branches-api'
import type { Branch } from '../../branches/types/branch'
import { createMockSalesApi } from '../api/mock-sales'
import type { InventoriesGateway, ProductsGateway } from '../types/sales'
import { InventoryPage } from './InventoryPage'

function axiosProblem(status: number, detail: string) {
  const error = new AxiosError('Request failed')
  error.response = {
    status,
    data: { detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return error
}

const BRANCHES: Branch[] = [1, 2].map((id) => ({
  id,
  code: `CN0${id}`,
  name: `Cơ sở ${id}`,
  status: 'ACTIVE',
  address: null,
  phone: null,
  capacity: null,
  openTime: '06:00',
  closeTime: '22:00',
  isDefault: id === 1,
  createdAt: '2026-12-01T00:00:00Z',
  updatedAt: '2026-12-01T00:00:00Z',
}))

async function chooseInventoryBranch(branchId: 1 | 2) {
  await screen.findByRole('option', { name: `Cơ sở ${branchId} (CN0${branchId})` })
  fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: String(branchId) },
  })
}

function renderInventoryPage(
  role: Role,
  options?: {
    products?: ProductsGateway
    inventories?: InventoriesGateway
  },
) {
  const mock = createMockSalesApi()
  const products = options?.products ?? mock.products
  const inventories = options?.inventories ?? mock.inventories
  vi.spyOn(branchesApi, 'list').mockResolvedValue(
    role === 'SUPER_ADMIN' ? BRANCHES : BRANCHES.slice(0, 1),
  )

  return {
    products,
    inventories,
    ...render(
      <App>
        <AuthContext.Provider
          value={{
            status: 'authenticated',
            user: { email: `${role.toLowerCase()}@gym.local`, role },
            sessionError: null,
            login: vi.fn(),
            register: vi.fn(),
            logout: vi.fn(),
            retrySession: vi.fn(),
            completePasswordChange: vi.fn(),
          }}
        >
          <BranchProvider>
            <BranchSwitcher />
            <InventoryPage products={products} inventories={inventories} />
          </BranchProvider>
        </AuthContext.Provider>
      </App>,
    ),
  }
}

afterEach(() => vi.restoreAllMocks())

describe('màn hình quản lý kho M-12a (F12)', () => {
  it('TC-F12.4.1-06b: lễ tân không có mục Kho trong menu, không mở được /kho và mở trực tiếp bị chặn', () => {
    expect(canOpen('RECEPTIONIST', '/kho')).toBe(false)
    expect(menuForRole('RECEPTIONIST').some((item) => item.path === '/kho')).toBe(false)

    const mock = createMockSalesApi()
    const listSpy = vi.spyOn(mock.inventories, 'list')
    renderInventoryPage('RECEPTIONIST', { inventories: mock.inventories, products: mock.products })

    expect(screen.getByText(/không có quyền/i)).toBeInTheDocument()
    expect(listSpy).not.toHaveBeenCalled()
  })

  it('TC-F12.4.1-01d: hiển thị đúng nhãn tình trạng Còn hàng, Sắp hết, Hết hàng và Ngừng bán', async () => {
    renderInventoryPage('BRANCH_MANAGER')

    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()
    expect(screen.getAllByText('Sắp hết').length).toBeGreaterThanOrEqual(1)
    expect(screen.getAllByText('Còn hàng').length).toBeGreaterThanOrEqual(1)
    expect(screen.getAllByText('Hết hàng').length).toBeGreaterThanOrEqual(1)
    expect(screen.getAllByText('Ngừng bán').length).toBeGreaterThanOrEqual(1)
  })

  it('TC-F12.4.1-02b, TC-F12.4.1-03b: hiện thẻ Cần nhập: N và gọi lọc theo tình trạng, từ khóa tìm kiếm', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const listSpy = vi.spyOn(mock.inventories, 'list')

    renderInventoryPage('BRANCH_MANAGER', { inventories: mock.inventories, products: mock.products })

    expect(await screen.findByText(/Cần nhập:\s*2/)).toBeInTheDocument()

    const searchInput = screen.getByPlaceholderText(/mã hàng hoặc tên sản phẩm/i)
    await user.type(searchInput, 'nuoc')
    await user.click(screen.getByRole('button', { name: 'Tìm kiếm' }))

    await waitFor(() =>
      expect(listSpy).toHaveBeenLastCalledWith(
        expect.objectContaining({
          q: 'nuoc',
          page: 0,
        }),
      ),
    )
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()
    expect(screen.queryByText('GANG-TAY')).not.toBeInTheDocument()
  })

  it('TC-F12.1.1-09b, TC-F12.4.1-05b: quản lý dùng kho chi nhánh mình; chủ chuỗi xem tồn theo ô chọn trên thanh trên', async () => {
    const mock = createMockSalesApi()
    const listSpy = vi.spyOn(mock.inventories, 'list')
    const summarySpy = vi.spyOn(mock.inventories, 'summary')
    const { unmount } = renderInventoryPage('BRANCH_MANAGER', {
      inventories: mock.inventories,
      products: mock.products,
    })

    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Thêm sản phẩm/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Sửa / })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Ngừng bán / })).not.toBeInTheDocument()
    expect(screen.queryByRole('combobox', { name: 'Chi nhánh đang xem' })).not.toBeInTheDocument()
    expect(listSpy).toHaveBeenCalledWith(expect.objectContaining({ branchId: undefined }))
    expect(summarySpy).toHaveBeenCalledWith(undefined)
    unmount()

    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories, products: mock.products })
    await chooseInventoryBranch(1)

    expect(await screen.findByRole('button', { name: /Thêm sản phẩm/ })).toBeInTheDocument()
    const firstRow = await screen.findByRole('row', { name: /NUOC-SUOI-500/ })
    expect(within(firstRow).getByText('20')).toBeVisible()
    expect(listSpy).toHaveBeenCalledWith(expect.objectContaining({ branchId: 1 }))
    expect(summarySpy).toHaveBeenLastCalledWith(1)
    expect(screen.queryByLabelText('Chi nhánh', { exact: true })).not.toBeInTheDocument()

    await chooseInventoryBranch(2)

    const secondRow = await screen.findByRole('row', { name: /NUOC-SUOI-500/ })
    expect(within(secondRow).getByText('50')).toBeVisible()
    expect(listSpy).toHaveBeenLastCalledWith(expect.objectContaining({ branchId: 2, page: 0 }))
    expect(summarySpy).toHaveBeenLastCalledWith(2)
  })

  it('TC-F12.4.1-08a: Toàn chuỗi hiện lời nhắc và không gọi API kho', async () => {
    const mock = createMockSalesApi()
    const listSpy = vi.spyOn(mock.inventories, 'list')
    const summarySpy = vi.spyOn(mock.inventories, 'summary')
    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories })

    const prompt = 'Chọn một chi nhánh trên thanh trên để xem trang này.'
    expect(await screen.findByText(prompt)).toBeVisible()
    expect(listSpy).not.toHaveBeenCalled()
    expect(summarySpy).not.toHaveBeenCalled()

    await chooseInventoryBranch(2)
    expect(await screen.findByText('NUOC-SUOI-500')).toBeVisible()
    listSpy.mockClear()
    summarySpy.mockClear()

    fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
      target: { value: '' },
    })
    expect(screen.getByText(prompt)).toBeVisible()
    expect(screen.queryByText('NUOC-SUOI-500')).not.toBeInTheDocument()
    expect(listSpy).not.toHaveBeenCalled()
    expect(summarySpy).not.toHaveBeenCalled()
  })

  it('TC-F12.4.1-05c: đổi chi nhánh đóng biểu mẫu cũ và thao tác kho dùng chi nhánh mới', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const importSpy = vi.spyOn(mock.inventories, 'importStock')
    const movementsSpy = vi.spyOn(mock.inventories, 'movements')
    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories })

    await chooseInventoryBranch(1)
    await user.click(await screen.findByRole('button', { name: 'Nhập hàng NUOC-SUOI-500' }))
    const oldDialog = within(await screen.findByRole('dialog'))
    await oldDialog.findByLabelText('Số lượng nhập')

    await chooseInventoryBranch(2)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(importSpy).not.toHaveBeenCalled()

    await user.click(await screen.findByRole('button', { name: 'Nhập hàng NUOC-SUOI-500' }))
    const dialog = within(await screen.findByRole('dialog'))
    await user.type(dialog.getByLabelText('Số lượng nhập'), '3')
    await user.click(dialog.getByRole('button', { name: 'Xác nhận nhập' }))
    await waitFor(() =>
      expect(importSpy).toHaveBeenCalledWith(expect.objectContaining({ branchId: 2, quantity: 3 })),
    )
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())

    await user.click(screen.getByRole('button', { name: 'Lịch sử NUOC-SUOI-500' }))
    await waitFor(() =>
      expect(movementsSpy).toHaveBeenCalledWith(
        expect.objectContaining({ branchId: 2, productId: 1 }),
      ),
    )
  })

  it('TC-F12.1.1-01b: chủ chuỗi tạo mới sản phẩm gửi đúng SKU và giá bán', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const createSpy = vi.spyOn(mock.products, 'create')

    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories, products: mock.products })
    await chooseInventoryBranch(1)
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Thêm sản phẩm/ }))
    const createDialog = await screen.findByRole('dialog')
    await user.type(within(createDialog).getByLabelText('Mã hàng (SKU)'), 'binh-nuoc')
    await user.type(within(createDialog).getByLabelText('Tên sản phẩm'), 'Bình nước 1L')
    await user.type(within(createDialog).getByLabelText('Đơn vị tính'), 'bình')
    await user.type(within(createDialog).getByLabelText('Giá bán (VND)'), '80000')
    await user.click(within(createDialog).getByRole('button', { name: 'Lưu sản phẩm' }))

    await waitFor(() =>
      expect(createSpy).toHaveBeenCalledWith({
        sku: 'binh-nuoc',
        name: 'Bình nước 1L',
        unit: 'bình',
        price: 80000,
      }),
    )
    expect(await screen.findByText('BINH-NUOC')).toBeInTheDocument()
  })

  it('TC-F12.1.1-06b: chủ chuỗi sửa sản phẩm khóa ô SKU và không gửi sku, status', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const updateSpy = vi.spyOn(mock.products, 'update')

    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories, products: mock.products })
    await chooseInventoryBranch(1)
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Sửa NUOC-SUOI-500' }))
    const editDialog = await screen.findByRole('dialog')
    expect(within(editDialog).getByLabelText('Mã hàng (SKU)')).toBeDisabled()
    await user.clear(within(editDialog).getByLabelText('Giá bán (VND)'))
    await user.type(within(editDialog).getByLabelText('Giá bán (VND)'), '12000')
    await user.click(within(editDialog).getByRole('button', { name: 'Lưu sản phẩm' }))

    await waitFor(() => expect(updateSpy).toHaveBeenCalledOnce())
    expect('sku' in updateSpy.mock.calls[0][1]).toBe(false)
    expect('status' in updateSpy.mock.calls[0][1]).toBe(false)
  })

  it('TC-F12.1.1-07b: chủ chuỗi xác nhận ngừng bán và mở bán lại sản phẩm', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const deactivateSpy = vi.spyOn(mock.products, 'deactivate')
    const activateSpy = vi.spyOn(mock.products, 'activate')

    renderInventoryPage('SUPER_ADMIN', { inventories: mock.inventories, products: mock.products })
    await chooseInventoryBranch(1)
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Ngừng bán NUOC-SUOI-500' }))
    const confirmOff = await screen.findByRole('dialog')
    await user.click(within(confirmOff).getByRole('button', { name: 'Xác nhận ngừng bán' }))
    await waitFor(() => expect(deactivateSpy).toHaveBeenCalledOnce())
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())

    await user.click(screen.getByRole('button', { name: 'Mở bán BANH-PROTEIN' }))
    const confirmOn = await screen.findByRole('dialog')
    await user.click(within(confirmOn).getByRole('button', { name: 'Xác nhận mở bán' }))
    await waitFor(() => expect(activateSpy).toHaveBeenCalledOnce())
  })

  it('TC-F12.2.1-01b, TC-F12.2.1-04b: nhập hàng cập nhật tồn và sản phẩm ngừng bán không nhập được', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const importSpy = vi.spyOn(mock.inventories, 'importStock')

    renderInventoryPage('BRANCH_MANAGER', { inventories: mock.inventories, products: mock.products })
    expect(await screen.findByText('KHAN')).toBeInTheDocument()

    expect(screen.getByRole('button', { name: 'Nhập hàng BANH-PROTEIN' })).toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Nhập hàng KHAN' }))
    const dialog = await screen.findByRole('dialog')
    await user.type(within(dialog).getByLabelText('Số lượng nhập'), '48')
    await user.type(within(dialog).getByLabelText('Giá nhập (VND, tùy chọn)'), '25000')
    await user.type(within(dialog).getByLabelText('Ghi chú (tùy chọn)'), 'Nhập bổ sung')
    await user.click(within(dialog).getByRole('button', { name: 'Xác nhận nhập' }))

    await waitFor(() =>
      expect(importSpy).toHaveBeenCalledWith({
        branchId: null,
        productId: 3,
        quantity: 48,
        unitCost: 25000,
        note: 'Nhập bổ sung',
      }),
    )
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh nhập số đếm thực tế, tự tính và hiện chênh lệch trước khi gửi', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const adjustSpy = vi.spyOn(mock.inventories, 'adjust')

    renderInventoryPage('BRANCH_MANAGER', { inventories: mock.inventories, products: mock.products })
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Điều chỉnh NUOC-SUOI-500' }))
    const dialog = await screen.findByRole('dialog')
    expect(dialog).toHaveTextContent(/Tồn hiện tại:\s*20/)

    const countInput = within(dialog).getByLabelText('Số đếm thực tế')
    await user.type(countInput, '20')
    expect(within(dialog).getByText(/Chênh lệch:\s*0/)).toBeInTheDocument()
    await user.click(within(dialog).getByRole('button', { name: 'Lưu điều chỉnh' }))
    expect(await within(dialog).findByText('Số lượng điều chỉnh phải khác 0.')).toBeInTheDocument()
    expect(adjustSpy).not.toHaveBeenCalled()

    await user.clear(countInput)
    await user.type(countInput, '23')
    expect(within(dialog).getByText(/Chênh lệch:\s*\+3/)).toBeInTheDocument()

    await user.clear(countInput)
    await user.type(countInput, '18')
    expect(within(dialog).getByText(/Chênh lệch:\s*-2/)).toBeInTheDocument()

    await user.type(within(dialog).getByLabelText('Lý do điều chỉnh'), 'Vỡ 2 chai')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu điều chỉnh' }))

    await waitFor(() =>
      expect(adjustSpy).toHaveBeenCalledWith({
        branchId: null,
        productId: 1,
        change: -2,
        note: 'Vỡ 2 chai',
      }),
    )
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('TC-F12.3.1-03b: điều chỉnh hiển thị nguyên văn thông báo lỗi ProblemDetail từ server', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    vi.spyOn(mock.inventories, 'adjust').mockRejectedValueOnce(
      axiosProblem(422, 'Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: 20.'),
    )

    renderInventoryPage('BRANCH_MANAGER', { inventories: mock.inventories, products: mock.products })
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Điều chỉnh NUOC-SUOI-500' }))
    const dialog = await screen.findByRole('dialog')
    await user.type(within(dialog).getByLabelText('Số đếm thực tế'), '0')
    await user.type(within(dialog).getByLabelText('Lý do điều chỉnh'), 'Kiểm tra lỗi')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu điều chỉnh' }))

    expect(
      await within(dialog).findByText('Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: 20.'),
    ).toBeInTheDocument()
  })

  it('TC-F12.3.2-01b: đặt mức cảnh báo mới và cập nhật tình trạng tồn', async () => {
    const user = userEvent.setup()
    const mock = createMockSalesApi()
    const minSpy = vi.spyOn(mock.inventories, 'setMinQuantity')

    renderInventoryPage('BRANCH_MANAGER', { inventories: mock.inventories, products: mock.products })
    expect(await screen.findByText('GANG-TAY')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Mức cảnh báo GANG-TAY' }))
    const dialog = await screen.findByRole('dialog')
    const minInput = within(dialog).getByLabelText('Mức cảnh báo mới')
    await user.clear(minInput)
    await user.type(minInput, '10')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu mức cảnh báo' }))

    await waitFor(() =>
      expect(minSpy).toHaveBeenCalledWith({
        branchId: null,
        productId: 2,
        minQuantity: 10,
      }),
    )
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('TC-F12.4.1-04b: mở ngăn kéo lịch sử kho hiện số có dấu, mã hóa đơn, lý do và người thao tác', async () => {
    const user = userEvent.setup()
    renderInventoryPage('BRANCH_MANAGER')
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Lịch sử NUOC-SUOI-500' }))
    const drawer = await screen.findByRole('dialog')
    expect(await within(drawer).findByText('HD000120')).toBeInTheDocument()
    expect(within(drawer).getByText('Vỡ 2 chai')).toBeInTheDocument()
    expect(within(drawer).getByText('+48')).toBeInTheDocument()
    expect(within(drawer).getByText('-3')).toBeInTheDocument()
    expect(within(drawer).getByText('-2')).toBeInTheDocument()
    expect(within(drawer).getAllByText('Nguyễn Văn Quản').length).toBeGreaterThanOrEqual(1)
  })

  it('TC-F12.4.1-01c: ở khung nhìn hẹp (360px), bỏ ghim phải cột Thao tác và ghim trái Mã hàng để đọc đủ dữ liệu', async () => {
    vi.spyOn(Grid, 'useBreakpoint').mockReturnValue({ xs: true, sm: false, md: false })

    for (const role of ['BRANCH_MANAGER', 'SUPER_ADMIN'] as const) {
      const { container, unmount } = renderInventoryPage(role)
      if (role === 'SUPER_ADMIN') await chooseInventoryBranch(1)
      expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()
      expect(container.querySelectorAll('.ant-table-cell-fix-end')).toHaveLength(0)
      expect(container.querySelectorAll('.ant-table-cell-fix-start').length).toBeGreaterThanOrEqual(
        1,
      )
      expect(screen.getByRole('button', { name: 'Nhập hàng NUOC-SUOI-500' })).toBeInTheDocument()
      unmount()
    }

    vi.spyOn(Grid, 'useBreakpoint').mockReturnValue({ xs: true, sm: true, md: true, lg: true })
    const desktop = renderInventoryPage('SUPER_ADMIN')
    await chooseInventoryBranch(1)
    expect(await screen.findByText('NUOC-SUOI-500')).toBeInTheDocument()
    expect(desktop.container.querySelectorAll('.ant-table-cell-fix-end').length).toBeGreaterThan(0)
    expect(desktop.container.querySelectorAll('.ant-table-cell-fix-start')).toHaveLength(0)
  })
})
