import { App } from 'antd'
import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { menuForRole } from '../../../layouts/staff-menu'
import { canOpen } from '../../../routes/route-access'
import { http } from '../../../services/http'
import type { PosCartItem, PosGateway, PosInvoiceDto, PosProductDto } from '../types/pos'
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

const PROMO_APPLIED_DATA = {
  invoiceId: 120,
  invoiceCode: 'HD000120',
  status: 'PENDING' as const,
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
}

const PROMO_REMOVED_DATA = {
  invoiceId: 120,
  invoiceCode: 'HD000120',
  status: 'PENDING' as const,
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
    invoiceDetail: vi.fn().mockResolvedValue({
      id: 120,
      code: 'HD000120',
      branchId: 1,
      memberId: null,
      memberCode: null,
      memberName: null,
      memberPhone: null,
      createdBy: 5,
      source: 'COUNTER',
      subtotal: 20000,
      discount: 0,
      promotionCode: null,
      total: 20000,
      status: 'PENDING',
      paidAt: null,
      refundedBy: null,
      refundedAt: null,
      refundReason: null,
      createdAt: '2026-12-03T08:00:00Z',
      updatedAt: '2026-12-03T08:00:00Z',
      items: [
        {
          id: 501,
          itemType: 'PRODUCT',
          packageId: null,
          productId: 12,
          description: 'Nước suối 500ml',
          quantity: 2,
          unitPrice: 10000,
          amount: 20000,
          discountAmount: 0,
        },
      ],
      payments: [],
    }),
    vietqr: vi.fn().mockResolvedValue({
      invoiceId: 120,
      invoiceCode: 'HD000120',
      total: 20000,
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

  it('TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-14b, thu tiền xong làm mới tồn và xóa giỏ', async () => {
    const user = userEvent.setup()
    const postSpy = vi.spyOn(http, 'post').mockResolvedValue({ data: PROMO_APPLIED_DATA })
    const deleteSpy = vi.spyOn(http, 'delete').mockResolvedValue({ data: PROMO_REMOVED_DATA })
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
    await user.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(postSpy).toHaveBeenCalledWith('/invoices/120/promotion', { code: 'HE2026' })
    expect(await screen.findByText(/Đã áp mã HE2026/)).toBeInTheDocument()
    expect(screen.getByText('15.000 đ')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Gỡ mã' }))
    expect(deleteSpy).toHaveBeenCalledWith('/invoices/120/promotion')
    expect(await screen.findByLabelText('Mã giảm giá')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Mã giảm giá'), 'HE2026')
    await user.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(await screen.findByText(/Đã áp mã HE2026/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(api.pay).toHaveBeenCalledWith(120, { method: 'CASH' })
    expect(await screen.findByText(/Đã thu tiền hóa đơn HD000120/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /In hóa đơn/ })).toBeInTheDocument()

    await waitFor(() => expect(listProducts).toHaveBeenCalledTimes(2))
    expect(await screen.findByText(/Tồn: 18 chai/)).toBeInTheDocument()
    expect(screen.getByText('Chưa có sản phẩm nào trong giỏ.')).toBeInTheDocument()
  })

  it('TC-F12.5.1-09c: mã VietQR tự tải lại theo tổng mới khi áp hoặc gỡ mã giảm giá và khóa Thu tiền khi đang xử lý mã', async () => {
    const user = userEvent.setup()
    let resolveApply!: (res: { data: typeof PROMO_APPLIED_DATA }) => void
    const postSpy = vi.spyOn(http, 'post').mockReturnValue(
      new Promise<{ data: typeof PROMO_APPLIED_DATA }>((resolve) => {
        resolveApply = resolve
      }),
    )
    const deleteSpy = vi.spyOn(http, 'delete').mockResolvedValue({ data: PROMO_REMOVED_DATA })
    const vietqr = vi
      .fn()
      .mockResolvedValueOnce({
        invoiceId: 120,
        invoiceCode: 'HD000120',
        total: 20000,
        bankId: '970436',
        bankName: 'Vietcombank',
        accountNo: '0123456789',
        accountName: 'GYM NHOM 6',
        transferContent: 'HD000120-20000',
        qrImageUrl: 'https://img.vietqr.io/image/20000.png',
      })
      .mockResolvedValueOnce({
        invoiceId: 120,
        invoiceCode: 'HD000120',
        total: 15000,
        bankId: '970436',
        bankName: 'Vietcombank',
        accountNo: '0123456789',
        accountName: 'GYM NHOM 6',
        transferContent: 'HD000120-15000',
        qrImageUrl: 'https://img.vietqr.io/image/15000.png',
      })
      .mockResolvedValueOnce({
        invoiceId: 120,
        invoiceCode: 'HD000120',
        total: 20000,
        bankId: '970436',
        bankName: 'Vietcombank',
        accountNo: '0123456789',
        accountName: 'GYM NHOM 6',
        transferContent: 'HD000120-20000-removed',
        qrImageUrl: 'https://img.vietqr.io/image/20000-removed.png',
      })

    const api = makeGateway({ vietqr })
    renderPosPage('RECEPTIONIST', api)

    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: /Chuyển khoản \(VietQR\)/ }))
    expect(await screen.findByText('HD000120-20000')).toBeInTheDocument()
    expect(vietqr).toHaveBeenCalledTimes(1)

    await user.type(screen.getByLabelText('Mã giảm giá'), 'HE2026')
    await user.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(postSpy).toHaveBeenCalledWith('/invoices/120/promotion', { code: 'HE2026' })

    expect(screen.getByRole('button', { name: 'Thu tiền' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Hủy hóa đơn' })).toBeDisabled()

    await act(async () => resolveApply({ data: PROMO_APPLIED_DATA }))
    expect(await screen.findByText('HD000120-15000')).toBeInTheDocument()
    expect(vietqr).toHaveBeenCalledTimes(2)
    expect(screen.getByRole('button', { name: 'Thu tiền' })).toBeEnabled()

    await user.click(screen.getByRole('button', { name: 'Gỡ mã' }))
    expect(deleteSpy).toHaveBeenCalledWith('/invoices/120/promotion')
    expect(await screen.findByText('HD000120-20000-removed')).toBeInTheDocument()
    expect(vietqr).toHaveBeenCalledTimes(3)
  })

  it('TC-F12.5.1-09d: tổng VietQR lệch tổng đang hiện thì tự tải lại hóa đơn để đồng bộ và cho phép thu tiền', async () => {
    const user = userEvent.setup()
    const vietqr = vi.fn().mockResolvedValue({
      invoiceId: 120,
      invoiceCode: 'HD000120',
      total: 15000,
      bankId: '970436',
      bankName: 'Vietcombank',
      accountNo: '0123456789',
      accountName: 'GYM NHOM 6',
      transferContent: 'HD000120-SYNCED-15000',
      qrImageUrl: 'https://img.vietqr.io/image/15000-synced.png',
    })
    const invoiceDetail = vi.fn().mockResolvedValue({
      id: 120,
      code: 'HD000120',
      branchId: 1,
      memberId: null,
      memberCode: null,
      memberName: null,
      memberPhone: null,
      createdBy: 5,
      source: 'COUNTER' as const,
      subtotal: 20000,
      discount: 5000,
      promotionCode: 'HE2026',
      total: 15000,
      status: 'PENDING' as const,
      paidAt: null,
      refundedBy: null,
      refundedAt: null,
      refundReason: null,
      createdAt: '2026-12-03T08:00:00Z',
      updatedAt: '2026-12-03T08:02:00Z',
      items: [
        {
          id: 501,
          itemType: 'PRODUCT',
          packageId: null,
          productId: 12,
          description: 'Nước suối 500ml',
          quantity: 2,
          unitPrice: 10000,
          amount: 20000,
          discountAmount: 5000,
        },
      ],
      payments: [],
    })

    const api = makeGateway({ vietqr, invoiceDetail })
    renderPosPage('RECEPTIONIST', api)

    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: /Chuyển khoản \(VietQR\)/ }))
    expect(await screen.findByText('HD000120-SYNCED-15000')).toBeInTheDocument()
    expect(invoiceDetail).toHaveBeenCalledWith(120)
    expect(vietqr).toHaveBeenCalledTimes(1)
    expect(screen.getByText(/Đã áp mã HE2026/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Thu tiền' })).toBeEnabled()
    expect(screen.queryByText(/Số tiền VietQR chưa khớp/)).not.toBeInTheDocument()
  })

  it('TC-F12.6.1-01c: hóa đơn mới lập sau khi thu tiền không giữ thông báo hay mã giao dịch của hóa đơn trước', async () => {
    const user = userEvent.setup()
    const secondInvoice: PosInvoiceDto = {
      ...CREATED_INVOICE,
      invoiceId: 121,
      invoiceCode: 'HD000121',
      subtotal: 10000,
      discount: 0,
      total: 10000,
    }
    const createInvoice = vi
      .fn()
      .mockResolvedValueOnce(CREATED_INVOICE)
      .mockResolvedValueOnce(secondInvoice)
    const vietqr = vi.fn().mockImplementation(async (id: number) => ({
      invoiceId: id,
      invoiceCode: id === 120 ? 'HD000120' : 'HD000121',
      total: id === 120 ? 20000 : 10000,
      bankId: '970436',
      bankName: 'Vietcombank',
      accountNo: '0123456789',
      accountName: 'GYM NHOM 6',
      transferContent: id === 120 ? 'HD000120' : 'HD000121',
      qrImageUrl: `https://img.vietqr.io/image/${id}.png`,
    }))
    const pay = vi
      .fn()
      .mockResolvedValueOnce({
        paymentId: 88,
        invoiceId: 120,
        invoiceCode: 'HD000120',
        method: 'BANK_TRANSFER',
        amount: 20000,
        status: 'PAID',
        paidAt: '2026-12-03T08:00:00Z',
        receivedBy: 5,
        receivedByName: 'Lê Lễ Tân',
        activatedMemberships: [],
      })
      .mockResolvedValueOnce({
        paymentId: 89,
        invoiceId: 121,
        invoiceCode: 'HD000121',
        method: 'BANK_TRANSFER',
        amount: 10000,
        status: 'PAID',
        paidAt: '2026-12-03T08:10:00Z',
        receivedBy: 5,
        receivedByName: 'Lê Lễ Tân',
        activatedMemberships: [],
      })

    const api = makeGateway({ createInvoice, vietqr, pay })
    renderPosPage('RECEPTIONIST', api)

    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()

    await user.click(screen.getByRole('radio', { name: /Chuyển khoản \(VietQR\)/ }))
    const refInput = await screen.findByLabelText('Mã giao dịch chuyển khoản')
    await user.type(refInput, 'FT120OLD')
    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))

    expect(pay).toHaveBeenNthCalledWith(1, 120, {
      method: 'BANK_TRANSFER',
      transactionRef: 'FT120OLD',
    })
    expect(await screen.findByText('Đã thu tiền hóa đơn HD000120.')).toBeInTheDocument()

    // Không bấm "Bán đơn mới" mà thêm món rồi lập ngay hóa đơn thứ hai HD000121
    await user.click(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText('HD000121')).toBeInTheDocument()

    expect(screen.queryByText('Đã thu tiền hóa đơn HD000120.')).not.toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'Tiền mặt' })).toBeChecked()

    await user.click(screen.getByRole('radio', { name: /Chuyển khoản \(VietQR\)/ }))
    const nextRefInput = await screen.findByLabelText('Mã giao dịch chuyển khoản')
    expect(nextRefInput).toHaveValue('')

    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(pay).toHaveBeenNthCalledWith(2, 121, { method: 'BANK_TRANSFER' })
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

  async function createInvoiceOnScreen(
    user: ReturnType<typeof userEvent.setup>,
    expectedCode = 'HD000120',
  ) {
    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(await screen.findByText(expectedCode)).toBeInTheDocument()
  }

  async function detailWithStatus(status: PosInvoiceDto['status']) {
    return { ...(await makeGateway().invoiceDetail(120)), status }
  }

  it('TC-F12.6.1-01d: mất phản hồi khi thu tiền thì đọc lại hóa đơn, hiện đã thanh toán và dọn giỏ', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      pay: vi.fn().mockRejectedValue(new AxiosError('Network Error', 'ERR_NETWORK')),
      invoiceDetail: vi.fn().mockResolvedValue(await detailWithStatus('PAID')),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)
    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(await screen.findByText('Hóa đơn HD000120 đã được thanh toán.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /In hóa đơn/ })).toBeInTheDocument()
    expect(screen.getByText('Chưa có sản phẩm nào trong giỏ.')).toBeInTheDocument()
  })

  it('TC-F12.6.1-03c: 422 vì hóa đơn đã bị hủy ở nơi khác thì không gợi ý hủy và cho bán đơn mới', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      pay: vi
        .fn()
        .mockRejectedValue(
          problemError(422, 'Hóa đơn đã được thanh toán hoặc đã bị hủy trước đó.'),
        ),
      invoiceDetail: vi.fn().mockResolvedValue(await detailWithStatus('CANCELLED')),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)
    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(await screen.findByText('Đã hủy')).toBeInTheDocument()
    expect(
      screen.getByText('Hóa đơn đã được thanh toán hoặc đã bị hủy trước đó.'),
    ).toBeInTheDocument()
    expect(screen.queryByText(/bấm "Hủy hóa đơn"/)).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Bán đơn mới' })).toBeInTheDocument()
  })

  it('TC-F12.5.1-10c: hủy bị từ chối vì hóa đơn đã thu ở nơi khác thì đồng bộ sang đã thanh toán', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      cancelInvoice: vi
        .fn()
        .mockRejectedValue(
          problemError(422, 'Chỉ có thể hủy hóa đơn đang ở trạng thái chờ thanh toán.'),
        ),
      invoiceDetail: vi.fn().mockResolvedValue(await detailWithStatus('PAID')),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)
    await user.click(screen.getByRole('button', { name: 'Hủy hóa đơn' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))
    expect(await screen.findByText('Đã thanh toán')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /In hóa đơn/ })).toBeInTheDocument()
    expect(screen.getByText('Chưa có sản phẩm nào trong giỏ.')).toBeInTheDocument()
  })

  it('TC-F12.5.1-09e: lấy VietQR bị từ chối vì hóa đơn không còn chờ thì đồng bộ trạng thái', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      vietqr: vi
        .fn()
        .mockRejectedValue(problemError(422, 'Hóa đơn này không ở trạng thái chờ thanh toán.')),
      invoiceDetail: vi.fn().mockResolvedValue(await detailWithStatus('PAID')),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)
    await user.click(screen.getByRole('radio', { name: /Chuyển khoản \(VietQR\)/ }))
    expect(await screen.findByText('Đã thanh toán')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Bán đơn mới' })).toBeInTheDocument()
  })

  it('TC-F12.5.1-09f: áp mã bị 409 thì đọc lại hóa đơn', async () => {
    const user = userEvent.setup()
    vi.spyOn(http, 'post').mockRejectedValue(
      problemError(409, 'Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác.'),
    )
    const api = makeGateway({
      invoiceDetail: vi.fn().mockResolvedValue(await detailWithStatus('CANCELLED')),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)
    await user.type(screen.getByLabelText('Mã giảm giá'), 'HE2026')
    await user.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(await screen.findByText('Đã hủy')).toBeInTheDocument()
    expect(api.invoiceDetail).toHaveBeenCalledWith(120)
  })

  it('TC-F12.5.1-02c: không thêm được món trong lúc đang lập hóa đơn', async () => {
    const user = userEvent.setup()
    let finish!: (invoice: PosInvoiceDto) => void
    const api = makeGateway({
      createInvoice: vi.fn(
        () =>
          new Promise<PosInvoiceDto>((resolve) => {
            finish = resolve
          }),
      ),
    })
    renderPosPage('RECEPTIONIST', api)
    await user.click(await screen.findByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Lập hóa đơn' }))
    expect(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' })).toBeDisabled()
    await act(async () => finish(CREATED_INVOICE))
    expect(await screen.findByText('HD000120')).toBeInTheDocument()
  })

  it('TC-F12.5.1-08c: sản phẩm không có đơn vị tính không hiện chữ null hay dấu gạch thừa', async () => {
    const user = userEvent.setup()
    const api = makeGateway({
      listProducts: vi.fn().mockResolvedValue([{ ...WATER, unit: null }]),
    })
    renderPosPage('RECEPTIONIST', api)
    expect(await screen.findByText('Tồn: 20')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' }))
    expect(screen.getByText('10.000 đ · Tồn: 20')).toBeInTheDocument()
    expect(screen.queryByText(/null/)).not.toBeInTheDocument()
  })

  it('hiện số tiền máy chủ đã thu, làm mới tồn kho khi hủy và giữ giỏ khách mới khi bấm Bán đơn mới', async () => {
    const user = userEvent.setup()
    const listProducts = vi
      .fn()
      .mockResolvedValueOnce([WATER])
      .mockResolvedValueOnce([{ ...WATER, quantity: 1 }])
      .mockResolvedValueOnce([{ ...WATER, quantity: 1 }])
    const api = makeGateway({
      listProducts,
      pay: vi
        .fn()
        .mockRejectedValueOnce(
          problemError(
            422,
            'Không đủ hàng: Nước suối 500ml chỉ còn 1 chai. Hủy hóa đơn này và lập hóa đơn mới.',
          ),
        )
        .mockResolvedValueOnce({
          paymentId: 89,
          invoiceId: 121,
          invoiceCode: 'HD000121',
          method: 'CASH',
          amount: 10000,
          status: 'PAID',
          paidAt: '2026-12-03T08:10:00Z',
          receivedBy: 5,
          receivedByName: 'Lê Lễ Tân',
          activatedMemberships: [],
        }),
      createInvoice: vi
        .fn()
        .mockResolvedValueOnce(CREATED_INVOICE)
        .mockResolvedValueOnce({
          ...CREATED_INVOICE,
          invoiceId: 121,
          invoiceCode: 'HD000121',
          total: 10000,
        }),
    })
    renderPosPage('RECEPTIONIST', api)
    await createInvoiceOnScreen(user)

    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    await user.click(screen.getByRole('button', { name: 'Hủy hóa đơn' }))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận hủy' }))

    expect(await screen.findByText('10.000 đ / chai · Tồn: 1')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Bán đơn mới' }))
    expect(screen.getByText('Chưa có sản phẩm nào trong giỏ.')).toBeInTheDocument()

    await createInvoiceOnScreen(user, 'HD000121')
    await user.click(screen.getByRole('button', { name: 'Thu tiền' }))
    expect(await screen.findByText('Đã thu tiền hóa đơn HD000121.')).toBeInTheDocument()
    expect(screen.getByText('Số tiền đã thu: 10.000 đ')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Thêm Nước suối 500ml' }))
    await user.click(screen.getByRole('button', { name: 'Bán đơn mới' }))
    expect(screen.queryByText('Chưa có sản phẩm nào trong giỏ.')).not.toBeInTheDocument()
    expect(screen.getByText('10.000 đ / chai · Tồn: 1')).toBeInTheDocument()
  })
})
