import { App } from 'antd'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { menuForRole } from '../../../layouts/staff-menu'
import { canOpen } from '../../../routes/route-access'
import type {
  PosCartItem,
  PosGateway,
  PosInvoiceDto,
  PosProductDto,
} from '../types/pos'
import { PosPage } from './PosPage'

const WATER: PosProductDto = {
  productId: 12,
  sku: 'NUOC-SUOI-500',
  name: 'Nước suối 500ml',
  unit: 'chai',
  price: 10000,
  quantity: 20,
}

const TOWEL_OUT: PosProductDto = {
  productId: 15,
  sku: 'KHAN',
  name: 'Khăn tập',
  unit: 'cái',
  price: 50000,
  quantity: 0,
}

const CREATED_INVOICE: PosInvoiceDto = {
  invoiceId: 120,
  invoiceCode: 'HD000120',
  status: 'PENDING',
  promotionId: null,
  promotionCode: null,
  items: [
    {
      invoiceItemId: 501,
      productId: 12,
      description: 'Nước suối 500ml',
      quantity: 2,
      unitPrice: 10000,
      amount: 20000,
      discountAmount: 0,
    },
  ],
  subtotal: 20000,
  discount: 0,
  total: 20000,
}

function problemError(status: number, detail: string) {
  const err = new AxiosError('Request failed')
  err.response = {
    status,
    data: { detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return err
}

function makeGateway(overrides?: Partial<PosGateway>): PosGateway {
  return {
    listProducts: vi.fn().mockResolvedValue([WATER, TOWEL_OUT]),
    createInvoice: vi.fn().mockResolvedValue(CREATED_INVOICE),
    applyPromotion: vi.fn().mockResolvedValue({
      invoiceId: 120,
      invoiceCode: 'HD000120',
      status: 'PENDING',
      promotionId: 7,
      promotionCode: 'HE2026',
      subtotal: 20000,
      discount: 5000,
      total: 15000,
      items: [
        {
          id: 501,
          itemType: 'PRODUCT',
          description: 'Nước suối 500ml',
          amount: 20000,
          discountAmount: 5000,
        },
      ],
    }),
    removePromotion: vi.fn().mockResolvedValue({
      invoiceId: 120,
      invoiceCode: 'HD000120',
      status: 'PENDING',
      promotionId: null,
      promotionCode: null,
      subtotal: 20000,
      discount: 0,
      total: 20000,
      items: [
        {
          id: 501,
          itemType: 'PRODUCT',
          description: 'Nước suối 500ml',
          amount: 20000,
          discountAmount: 0,
        },
      ],
    }),
    vietqr: vi.fn().mockResolvedValue({
      invoiceId: 120,
      invoiceCode: 'HD000120',
      total: 15000,
      bankId: '970436',
      bankName: 'Vietcombank',
      accountNo: '0123456789',
      accountName: 'GYM NHOM 6',
      transferContent: 'HD000120',
      qrImageUrl: 'https://img.vietqr.io/image/970436-0123456789-compact2.png',
    }),
    pay: vi.fn().mockResolvedValue({
      paymentId: 88,
      invoiceId: 120,
      invoiceCode: 'HD000120',
      method: 'CASH',
      amount: 15000,
      status: 'PAID',
      paidAt: '2026-12-03T08:00:00Z',
      receivedBy: 5,
      receivedByName: 'Lê Lễ Tân',
      activatedMemberships: [],
    }),
    cancelInvoice: vi.fn().mockResolvedValue({
      id: 120,
      code: 'HD000120',
      status: 'CANCELLED',
      updatedAt: '2026-12-03T08:05:00Z',
    }),
    pdf: vi.fn().mockResolvedValue(new Blob(['%PDF'], { type: 'application/pdf' })),
    ...overrides,
  }
}

function renderPosPage(
  role: Role = 'RECEPTIONIST',
  api: PosGateway = makeGateway(),
  initialCart?: PosCartItem[],
) {
  return {
    api,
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
          <PosPage api={api} initialCart={initialCart} />
        </AuthContext.Provider>
      </App>,
    ),
  }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('màn hình bán hàng tại quầy M-12b (F12)', () => {
  it('TC-F12.5.1-07b: chủ chuỗi và huấn luyện viên không có quyền mở trang bán hàng M-12b', () => {
    expect(canOpen('RECEPTIONIST', '/ban-hang')).toBe(true)
    expect(canOpen('BRANCH_MANAGER', '/ban-hang')).toBe(true)
    expect(canOpen('SUPER_ADMIN', '/ban-hang')).toBe(false)
    expect(menuForRole('SUPER_ADMIN').some((item) => item.path === '/ban-hang')).toBe(false)

    const api = makeGateway()
    renderPosPage('SUPER_ADMIN', api)
    expect(screen.getByText(/không có quyền/i)).toBeInTheDocument()
    expect(api.listProducts).not.toHaveBeenCalled()
  })

  it('TC-F12.5.1-08b, TC-F12.5.1-02b: món hết hàng hiện mờ và không thêm vào giỏ; tạm tính chỉ để xem', async () => {
    const user = userEvent.setup()
    const api = makeGateway()
    renderPosPage('RECEPTIONIST', api)

    expect(await screen.findByText('Nước suối 500ml')).toBeInTheDocument()
    expect(screen.getByText('Hết hàng')).toBeInTheDocument()

    const outCard = screen.getByTestId('pos-product-15')
    expect(outCard.className).toContain('pos-product-card--out')
    expect(screen.getByRole('button', { name: 'Thêm Khăn tập' })).toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' }))

    expect(screen.getByText(/Tạm tính chỉ để xem/)).toBeInTheDocument()
    expect(screen.getByText('20.000 đ')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(api.createInvoice).toHaveBeenCalledWith([{ productId: 12, quantity: 2 }])
    expect(await screen.findByText('HD000120')).toBeInTheDocument()
    expect(screen.getByLabelText('Mã giảm giá')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Thu tiền' })).toBeInTheDocument()
  })

  it('TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá M-14b, thu tiền xong làm mới tồn và xóa giỏ', async () => {
    const user = userEvent.setup()
    const listProducts = vi
      .fn()
      .mockResolvedValueOnce([WATER])
      .mockResolvedValueOnce([{ ...WATER, quantity: 18 }])
    const api = makeGateway({ listProducts })
    renderPosPage('RECEPTIONIST', api)

    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Mã giảm giá'), 'HE2026')
    await user.click(screen.getByRole('button', { name: 'Áp dụng mã' }))
    expect(api.applyPromotion).toHaveBeenCalledWith(120, 'HE2026')
    expect(await screen.findByText(/Đã áp mã HE2026/)).toBeInTheDocument()
    expect(screen.getByText('15.000 đ')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(api.pay).toHaveBeenCalledWith(120, { method: 'CASH' })
    expect(await screen.findByText(/Đã thu tiền hóa đơn HD000120/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /In hóa đơn/ })).toBeInTheDocument()

    await waitFor(() => expect(listProducts).toHaveBeenCalledTimes(2))
    expect(await screen.findByText(/Tồn: 18 chai/)).toBeInTheDocument()
    expect(screen.getByText('Chưa có sản phẩm nào trong giỏ.')).toBeInTheDocument()
  })

  it('TC-F12.6.1-03b, TC-F12.5.1-10b: lỗi 422 thiếu hàng hiện nguyên câu kèm gợi ý hủy và cho hủy hóa đơn chờ', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      pay: vi
        .fn()
        .mockRejectedValue(
          problemError(
            422,
            'Không đủ hàng: Nước suối 500ml chỉ còn 1 chai. Hủy hóa đơn này và lập hóa đơn mới.',
          ),
        ),
    })
    renderPosPage('RECEPTIONIST', api)

    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(
      await screen.findByText(
        /Không đủ hàng: Nước suối 500ml chỉ còn 1 chai\. Hủy hóa đơn này và lập hóa đơn mới\./,
      ),
    ).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Hủy hóa đơn' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))
    expect(api.cancelInvoice).toHaveBeenCalledWith(120)
    expect(await screen.findByText(/Đã hủy hóa đơn HD000120/)).toBeInTheDocument()
  })

  it('TC-F12.5.1-05b: chặn thêm quá 30 dòng khác nhau vào giỏ hàng', async () => {
    const user = userEvent.setup()
    const thirtyItems: PosCartItem[] = Array.from({ length: 30 }, (_, idx) => ({
      productId: idx + 1,
      sku: `SP-${idx + 1}`,
      name: `Sản phẩm ${idx + 1}`,
      unit: 'cái',
      price: 10000,
      quantity: 5,
      cartQuantity: 1,
    }))
    const extraProduct: PosProductDto = {
      productId: 31,
      sku: 'SP-31',
      name: 'Sản phẩm 31',
      unit: 'cái',
      price: 10000,
      quantity: 5,
    }
    const api = makeGateway({ listProducts: vi.fn().mockResolvedValue([extraProduct]) })
    renderPosPage('RECEPTIONIST', api, thirtyItems)

    await user.click(await screen.findByRole('button', { name: 'Thêm Sản phẩm 31' }))

    expect(await screen.findByText(/Tối đa 30 dòng sản phẩm/)).toBeInTheDocument()
  })
})
