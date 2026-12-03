import { http } from '../../../services/http'
import type { InventoriesGateway, InventoryQuery, StockMovementQuery } from '../types/sales'

function buildInventoryParams(query: InventoryQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {
    page: query.page,
    size: query.size,
  }
  if (query.branchId !== undefined) params.branchId = query.branchId
  const trimmedQ = query.q?.trim()
  if (trimmedQ) params.q = trimmedQ
  if (query.stockStatus && query.stockStatus.length > 0) {
    params.stockStatus = query.stockStatus.join(',')
  }
  if (query.productStatus) params.productStatus = query.productStatus
  return params
}

function buildMovementParams(query: StockMovementQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {
    productId: query.productId,
    page: query.page,
    size: query.size,
  }
  if (query.branchId !== undefined) params.branchId = query.branchId
  if (query.type) params.type = query.type
  if (query.fromDate) params.fromDate = query.fromDate
  if (query.toDate) params.toDate = query.toDate
  return params
}

export const liveInventoriesApi: InventoriesGateway = {
  list: async (query) =>
    (await http.get('/inventories', { params: buildInventoryParams(query) })).data,
  summary: async (branchId) =>
    (await http.get('/inventories/summary', { params: branchId !== undefined ? { branchId } : {} }))
      .data,
  importStock: async (input) => (await http.post('/inventories/imports', input)).data,
  adjust: async (input) => (await http.post('/inventories/adjustments', input)).data,
  setMinQuantity: async (input) => (await http.put('/inventories/min-quantity', input)).data,
  movements: async (query) =>
    (await http.get('/inventories/movements', { params: buildMovementParams(query) })).data,
}

async function gateway(): Promise<InventoriesGateway> {
  if (import.meta.env.DEV && import.meta.env.VITE_F12_MOCK === 'true') {
    return (await import('./mock-sales')).mockInventoriesApi
  }
  return liveInventoriesApi
}

export const inventoriesApi: InventoriesGateway = {
  list: async (query) => (await gateway()).list(query),
  summary: async (branchId) => (await gateway()).summary(branchId),
  importStock: async (input) => (await gateway()).importStock(input),
  adjust: async (input) => (await gateway()).adjust(input),
  setMinQuantity: async (input) => (await gateway()).setMinQuantity(input),
  movements: async (query) => (await gateway()).movements(query),
}
