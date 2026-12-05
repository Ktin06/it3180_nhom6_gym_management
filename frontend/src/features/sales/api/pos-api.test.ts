import { afterEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { invoicesApi } from '../../invoices/api/invoices'
import { posApi } from './pos-api'

afterEach(() => {
  vi.restoreAllMocks()
})

describe('posApi (F12 M-12b)', () => {
  it('TC-F12.5.1-01b: gọi đúng API hàng bán, lập hóa đơn chỉ gửi productId/quantity và áp mã khuyến mãi', async () => {
    const getSpy = vi.spyOn(http, 'get').mockResolvedValue({ data: [] })
    const postSpy = vi.spyOn(http, 'post').mockResolvedValue({ data: {} })
    const deleteSpy = vi.spyOn(http, 'delete').mockResolvedValue({ data: {} })
    const paySpy = vi.spyOn(invoicesApi, 'pay').mockResolvedValue({} as never)

    await posApi.listProducts('nuoc')
    expect(getSpy).toHaveBeenCalledWith('/pos/products', { params: { q: 'nuoc' } })

    await posApi.createInvoice([{ productId: 12, quantity: 2 }])
    expect(postSpy).toHaveBeenCalledWith('/pos/invoices', {
      items: [{ productId: 12, quantity: 2 }],
    })

    await posApi.applyPromotion(120, 'HE2026')
    expect(postSpy).toHaveBeenCalledWith('/invoices/120/promotion', { code: 'HE2026' })

    await posApi.removePromotion(120)
    expect(deleteSpy).toHaveBeenCalledWith('/invoices/120/promotion')

    await posApi.pay(120, { method: 'CASH' })
    expect(paySpy).toHaveBeenCalledWith(120, { method: 'CASH' })
  })
})
