import type {
  CancelledInvoice,
  PayInvoiceInput,
  PaymentConfirmation,
  VietQrPayment,
} from '../../invoices/types/invoice'

export interface PosProductDto {
  productId: number
  sku: string
  name: string
  unit: string
  price: number
  quantity: number
}

export interface PosCartLineInput {
  productId: number
  quantity: number
}

export interface PosCartItem extends PosProductDto {
  cartQuantity: number
}

export interface PosInvoiceLineDto {
  invoiceItemId: number
  productId: number
  description: string
  quantity: number
  unitPrice: number
  amount: number
  discountAmount: number
}

export interface PosInvoiceDto {
  invoiceId: number
  invoiceCode: string
  status: 'PENDING' | 'PAID' | 'CANCELLED' | 'REFUNDED'
  promotionId?: number | null
  promotionCode?: string | null
  items: PosInvoiceLineDto[]
  subtotal: number
  discount: number
  total: number
}

export interface PosInvoiceDiscountItemDto {
  id: number
  itemType: string
  description: string
  amount: number
  discountAmount: number
}

export interface PosInvoiceDiscountDto {
  invoiceId: number
  invoiceCode: string
  status: 'PENDING' | 'PAID' | 'CANCELLED' | 'REFUNDED'
  promotionId: number | null
  promotionCode: string | null
  subtotal: number
  discount: number
  total: number
  items: PosInvoiceDiscountItemDto[]
}

export interface PosGateway {
  listProducts(q?: string): Promise<PosProductDto[]>
  createInvoice(items: PosCartLineInput[]): Promise<PosInvoiceDto>
  applyPromotion(invoiceId: number, code: string): Promise<PosInvoiceDiscountDto>
  removePromotion(invoiceId: number): Promise<PosInvoiceDiscountDto>
  vietqr(invoiceId: number): Promise<VietQrPayment>
  pay(invoiceId: number, input: PayInvoiceInput): Promise<PaymentConfirmation>
  cancelInvoice(invoiceId: number): Promise<CancelledInvoice>
  pdf(invoiceId: number): Promise<Blob>
}
