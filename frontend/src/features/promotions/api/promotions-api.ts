import { http } from '../../../services/http'
import type { PageResponse } from '../../../services/list-types'
import type {
  CreatePromotionInput,
  InvoiceDiscountDto,
  Promotion,
  PromotionQuery,
  UpdatePromotionInput,
} from '../types/promotion'

export const promotionsApi = {
  async list(params: PromotionQuery) {
    const { data } = await http.get<PageResponse<Promotion>>('/promotions', { params })
    return data
  },
  async detail(id: number) {
    const { data } = await http.get<Promotion>(`/promotions/${id}`)
    return data
  },
  async create(input: CreatePromotionInput) {
    const { data } = await http.post<Promotion>('/promotions', input)
    return data
  },
  async update(id: number, input: UpdatePromotionInput) {
    const { data } = await http.put<Promotion>(`/promotions/${id}`, input)
    return data
  },
  async deactivate(id: number) {
    const { data } = await http.put<Promotion>(`/promotions/${id}/deactivate`)
    return data
  },
  async activate(id: number) {
    const { data } = await http.put<Promotion>(`/promotions/${id}/activate`)
    return data
  },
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
