import type { PosGateway, PosInvoiceDto, PosProductDto } from '../types/pos'

/** Dữ liệu giả khi backend F12/F14 chưa gộp (`VITE_F12_MOCK=true`). */
export function createMockPosApi(): PosGateway {
  const products: PosProductDto[] = [
    {
      productId: 12,
      sku: 'NUOC-SUOI-500',
      name: 'Nước suối 500ml',
      unit: 'chai',
      price: 10000,
      quantity: 20,
    },
    {
      productId: 15,
      sku: 'KHAN-TAP',
      name: 'Khăn tập thể thao',
      unit: 'cái',
      price: 50000,
      quantity: 0,
    },
    {
      productId: 20,
      sku: 'GANG-TAY-L',
      name: 'Găng tay tập gym',
      unit: 'đôi',
      price: 150000,
      quantity: 8,
    },
  ]
  let currentInvoice: PosInvoiceDto | null = null

  return {
    listProducts: async (q) => {
      const keyword = q?.trim().toLowerCase() ?? ''
      return products
        .filter(
          (p) =>
            !keyword ||
            p.name.toLowerCase().includes(keyword) ||
            p.sku.toLowerCase().includes(keyword),
        )
        .map((p) => ({ ...p }))
    },

    createInvoice: async (items) => {
      let itemSeq = 500
      const lines = items.map((line) => {
        const prod = products.find((p) => p.productId === line.productId)
        if (!prod) throw new Error('Sản phẩm không tồn tại.')
        itemSeq += 1
        const amount = prod.price * line.quantity
        return {
          invoiceItemId: itemSeq,
          productId: prod.productId,
          description: prod.name,
          quantity: line.quantity,
          unitPrice: prod.price,
          amount,
          discountAmount: 0,
        }
      })
      const subtotal = lines.reduce((sum, l) => sum + l.amount, 0)
      currentInvoice = {
        invoiceId: 120,
        invoiceCode: 'HD000120',
        status: 'PENDING',
        promotionId: null,
        promotionCode: null,
        items: lines,
        subtotal,
        discount: 0,
        total: subtotal,
      }
      return currentInvoice
    },

    applyPromotion: async (invoiceId, code) => {
      if (!currentInvoice || currentInvoice.invoiceId !== invoiceId) {
        throw new Error('Hóa đơn không tồn tại.')
      }
      const trimmed = code.trim().toUpperCase()
      if (!trimmed) throw new Error('Vui lòng nhập mã giảm giá.')
      const discount = trimmed === 'HE2026' ? Math.round(currentInvoice.subtotal * 0.1) : 10000
      currentInvoice = {
        ...currentInvoice,
        promotionId: 7,
        promotionCode: trimmed,
        discount,
        total: Math.max(0, currentInvoice.subtotal - discount),
      }
      return {
        invoiceId: currentInvoice.invoiceId,
        invoiceCode: currentInvoice.invoiceCode,
        status: currentInvoice.status,
        promotionId: 7,
        promotionCode: trimmed,
        subtotal: currentInvoice.subtotal,
        discount,
        total: currentInvoice.total,
        items: currentInvoice.items.map((it) => ({
          id: it.invoiceItemId,
          itemType: 'PRODUCT',
          description: it.description,
          amount: it.amount,
          discountAmount: 0,
        })),
      }
    },

    removePromotion: async (invoiceId) => {
      if (!currentInvoice || currentInvoice.invoiceId !== invoiceId) {
        throw new Error('Hóa đơn không tồn tại.')
      }
      currentInvoice = {
        ...currentInvoice,
        promotionId: null,
        promotionCode: null,
        discount: 0,
        total: currentInvoice.subtotal,
      }
      return {
        invoiceId: currentInvoice.invoiceId,
        invoiceCode: currentInvoice.invoiceCode,
        status: currentInvoice.status,
        promotionId: null,
        promotionCode: null,
        subtotal: currentInvoice.subtotal,
        discount: 0,
        total: currentInvoice.total,
        items: currentInvoice.items.map((it) => ({
          id: it.invoiceItemId,
          itemType: 'PRODUCT',
          description: it.description,
          amount: it.amount,
          discountAmount: 0,
        })),
      }
    },

    vietqr: async (invoiceId) => ({
      invoiceId,
      invoiceCode: currentInvoice?.invoiceCode ?? 'HD000120',
      total: currentInvoice?.total ?? 0,
      bankId: '970436',
      bankName: 'Vietcombank',
      accountNo: '0123456789',
      accountName: 'GYM NHOM 6',
      transferContent: currentInvoice?.invoiceCode ?? 'HD000120',
      qrImageUrl: '',
    }),

    pay: async (invoiceId, input) => {
      if (!currentInvoice || currentInvoice.invoiceId !== invoiceId) {
        throw new Error('Hóa đơn không tồn tại.')
      }
      for (const line of currentInvoice.items) {
        const prod = products.find((p) => p.productId === line.productId)
        if (!prod || prod.quantity < line.quantity) {
          throw new Error(
            `Không đủ hàng: ${line.description} chỉ còn ${prod?.quantity ?? 0}. Hủy hóa đơn này và lập hóa đơn mới.`,
          )
        }
      }
      for (const line of currentInvoice.items) {
        const prod = products.find((p) => p.productId === line.productId)
        if (prod) prod.quantity -= line.quantity
      }
      currentInvoice = { ...currentInvoice, status: 'PAID' }
      return {
        paymentId: 88,
        invoiceId,
        invoiceCode: currentInvoice.invoiceCode,
        method: input.method,
        amount: currentInvoice.total,
        status: 'PAID',
        paidAt: new Date().toISOString(),
        receivedBy: 5,
        receivedByName: 'Nhân viên quầy',
        activatedMemberships: [],
      }
    },

    cancelInvoice: async (invoiceId) => {
      if (currentInvoice && currentInvoice.invoiceId === invoiceId) {
        currentInvoice = { ...currentInvoice, status: 'CANCELLED' }
      }
      return {
        id: invoiceId,
        code: currentInvoice?.invoiceCode ?? 'HD000120',
        status: 'CANCELLED',
        updatedAt: new Date().toISOString(),
      }
    },

    pdf: async () => new Blob(['%PDF-1.4\n% mock'], { type: 'application/pdf' }),
  }
}
