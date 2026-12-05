import { afterEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { inventoriesApi, liveInventoriesApi } from './inventories-api'
import { liveProductsApi, productsApi } from './products-api'

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllEnvs()
})

describe('kết nối API sản phẩm và kho F12', () => {
  it('gửi đúng endpoint danh mục sản phẩm (POST/PUT/deactivate/activate)', async () => {
    const createPayload = { sku: 'NUOC-SUOI-500', name: 'Nước suối 500ml', unit: 'chai', price: 10000 }
    const updatePayload = { name: 'Nước suối 500ml', unit: 'chai', price: 12000 }
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: { id: 12, ...createPayload, status: 'ACTIVE' } })
    const put = vi.spyOn(http, 'put').mockResolvedValue({ data: { id: 12, ...updatePayload, status: 'ACTIVE' } })

    await liveProductsApi.create(createPayload)
    expect(post).toHaveBeenCalledWith('/products', createPayload)

    await liveProductsApi.update(12, updatePayload)
    expect(put).toHaveBeenNthCalledWith(1, '/products/12', updatePayload)

    await liveProductsApi.deactivate(12)
    expect(put).toHaveBeenNthCalledWith(2, '/products/12/deactivate')

    await liveProductsApi.activate(12)
    expect(put).toHaveBeenNthCalledWith(3, '/products/12/activate')
  })

  it('gửi đúng bộ lọc tồn kho, tóm tắt cần nhập và lịch sử kho', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: { content: [] } })

    await liveInventoriesApi.list({
      branchId: 1,
      q: '  nuoc ',
      stockStatus: ['LOW', 'OUT'],
      productStatus: 'ACTIVE',
      page: 0,
      size: 20,
    })
    expect(get).toHaveBeenNthCalledWith(1, '/inventories', {
      params: {
        branchId: 1,
        q: 'nuoc',
        stockStatus: 'LOW,OUT',
        productStatus: 'ACTIVE',
        page: 0,
        size: 20,
      },
    })

    await liveInventoriesApi.summary(2)
    expect(get).toHaveBeenNthCalledWith(2, '/inventories/summary', { params: { branchId: 2 } })

    await liveInventoriesApi.movements({
      branchId: 1,
      productId: 12,
      type: 'OUT',
      fromDate: '2026-12-01',
      toDate: '2026-12-03',
      page: 0,
      size: 20,
    })
    expect(get).toHaveBeenNthCalledWith(3, '/inventories/movements', {
      params: {
        branchId: 1,
        productId: 12,
        type: 'OUT',
        fromDate: '2026-12-01',
        toDate: '2026-12-03',
        page: 0,
        size: 20,
      },
    })
  })

  it('gửi đúng request nhập hàng, điều chỉnh kho và đặt mức cảnh báo', async () => {
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: { id: 301 } })
    const put = vi.spyOn(http, 'put').mockResolvedValue({ data: { productId: 12 } })

    await liveInventoriesApi.importStock({
      branchId: null,
      productId: 12,
      quantity: 48,
      unitCost: 6000,
      note: 'Nhập lô đầu tháng',
    })
    expect(post).toHaveBeenNthCalledWith(1, '/inventories/imports', {
      branchId: null,
      productId: 12,
      quantity: 48,
      unitCost: 6000,
      note: 'Nhập lô đầu tháng',
    })

    await liveInventoriesApi.adjust({
      branchId: null,
      productId: 12,
      change: -2,
      note: 'Vỡ 2 chai',
    })
    expect(post).toHaveBeenNthCalledWith(2, '/inventories/adjustments', {
      branchId: null,
      productId: 12,
      change: -2,
      note: 'Vỡ 2 chai',
    })

    await liveInventoriesApi.setMinQuantity({ branchId: 1, productId: 12, minQuantity: 24 })
    expect(put).toHaveBeenCalledWith('/inventories/min-quantity', {
      branchId: 1,
      productId: 12,
      minQuantity: 24,
    })
  })

  it('không tự rơi về mock khi API thật lỗi', async () => {
    vi.stubEnv('VITE_F12_MOCK', 'false')
    vi.spyOn(http, 'post').mockRejectedValue(new Error('API kho lỗi'))
    await expect(
      productsApi.create({ sku: 'A', name: 'Sản phẩm A', unit: null, price: 1000 }),
    ).rejects.toThrow('API kho lỗi')
    await expect(
      inventoriesApi.importStock({ branchId: null, productId: 1, quantity: 5 }),
    ).rejects.toThrow('API kho lỗi')
  })
})
