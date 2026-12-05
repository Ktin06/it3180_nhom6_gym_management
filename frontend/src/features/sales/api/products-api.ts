import { http } from '../../../services/http'
import type { ProductsGateway } from '../types/sales'

export const liveProductsApi: ProductsGateway = {
  create: async (input) => (await http.post('/products', input)).data,
  update: async (id, input) => (await http.put(`/products/${id}`, input)).data,
  deactivate: async (id) => (await http.put(`/products/${id}/deactivate`)).data,
  activate: async (id) => (await http.put(`/products/${id}/activate`)).data,
}

async function gateway(): Promise<ProductsGateway> {
  if (import.meta.env.DEV && import.meta.env.VITE_F12_MOCK === 'true') {
    return (await import('./mock-sales')).mockProductsApi
  }
  return liveProductsApi
}

export const productsApi: ProductsGateway = {
  create: async (input) => (await gateway()).create(input),
  update: async (id, input) => (await gateway()).update(id, input),
  deactivate: async (id) => (await gateway()).deactivate(id),
  activate: async (id) => (await gateway()).activate(id),
}
