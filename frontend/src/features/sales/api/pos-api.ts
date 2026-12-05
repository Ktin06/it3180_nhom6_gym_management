import axios from 'axios'
import { errorMessage } from '../../../services/api-error'
import { http } from '../../../services/http'
import { invoicesApi } from '../../invoices/api/invoices'
import type {
  PosCartLineInput,
  PosGateway,
  PosInvoiceDiscountDto,
  PosInvoiceDto,
  PosProductDto,
} from '../types/pos'

/** Định dạng tiền VNĐ theo `10.000 đ` khớp đặc tả F12/F14. */
export function formatPosVnd(amount: number): string {
  return `${Math.round(amount).toLocaleString('vi-VN')} đ`
}

/** Ưu tiên thông báo lỗi chi tiết `detail` hoặc lỗi trường từ backend. */
export function posErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as
      | { detail?: unknown; errors?: Record<string, unknown> }
      | undefined
    if (data?.errors && typeof data.errors === 'object') {
      const firstField = Object.values(data.errors).find(
        (v) => typeof v === 'string' && v.trim().length > 0,
      )
      if (typeof firstField === 'string') return firstField
    }
    if (typeof data?.detail === 'string' && data.detail.trim()) {
      return data.detail
    }
  }
  return errorMessage(error)
}

export const posApi: PosGateway = {
  listProducts: async (q) =>
    (
      await http.get<PosProductDto[]>('/pos/products', {
        params: q && q.trim() ? { q: q.trim() } : undefined,
      })
    ).data,

  createInvoice: async (items: PosCartLineInput[]) =>
    (
      await http.post<PosInvoiceDto>('/pos/invoices', {
        items: items.map(({ productId, quantity }) => ({ productId, quantity })),
      })
    ).data,

  applyPromotion: async (invoiceId, code) =>
    (await http.post<PosInvoiceDiscountDto>(`/invoices/${invoiceId}/promotion`, { code })).data,

  removePromotion: async (invoiceId) =>
    (await http.delete<PosInvoiceDiscountDto>(`/invoices/${invoiceId}/promotion`)).data,

  vietqr: (invoiceId) => invoicesApi.vietqr(invoiceId),

  pay: (invoiceId, input) => invoicesApi.pay(invoiceId, input),

  cancelInvoice: (invoiceId) => invoicesApi.cancel(invoiceId),

  pdf: (invoiceId) => invoicesApi.pdf(invoiceId),
}
