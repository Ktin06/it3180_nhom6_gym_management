import { http } from '../../../services/http'
import type { InvoiceDiscountDto } from '../types/promotion'

export const promotionsApi = {
  async apply(invoiceId: number, code: string): Promise<InvoiceDiscountDto> {
    const { data } = await http.post<InvoiceDiscountDto>(`/invoices/${invoiceId}/promotion`, {
      code,
    })
    return data
  },
  async remove(invoiceId: number): Promise<InvoiceDiscountDto> {
    const { data } = await http.delete<InvoiceDiscountDto>(`/invoices/${invoiceId}/promotion`)
    return data
  },
}
