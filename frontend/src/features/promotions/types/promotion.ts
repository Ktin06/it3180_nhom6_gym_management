export interface InvoiceDiscountDto {
  invoiceId: number
  invoiceCode: string
  status: 'PENDING'
  promotionId: number | null
  promotionCode: string | null
  subtotal: number
  discount: number
  total: number
  items: {
    id: number
    itemType: string
    description: string
    amount: number
    discountAmount: number
  }[]
}
