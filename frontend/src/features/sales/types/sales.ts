import type { PageQuery, PageResponse } from '../../../services/list-types'

export type ProductStatus = 'ACTIVE' | 'INACTIVE'
export type StockStatus = 'OK' | 'LOW' | 'OUT'
export type StockMovementType = 'IN' | 'OUT' | 'ADJUST'

export interface ProductDto {
  id: number
  sku: string
  name: string
  unit: string | null
  price: number
  status: ProductStatus
  createdAt: string
  updatedAt: string
}

export interface CreateProductInput {
  sku: string
  name: string
  unit?: string | null
  price: number
}

export interface UpdateProductInput {
  name: string
  unit?: string | null
  price: number
}

export interface InventoryRowDto {
  productId: number
  sku: string
  name: string
  unit: string | null
  price: number
  productStatus: ProductStatus
  branchId: number
  quantity: number
  minQuantity: number
  stockStatus: StockStatus
}

export interface InventoryQuery extends PageQuery {
  branchId?: number
  q?: string
  stockStatus?: StockStatus[]
  productStatus?: ProductStatus
}

export interface InventorySummaryDto {
  branchId: number
  lowCount: number
  outCount: number
  needRestockCount: number
}

export interface StockImportInput {
  branchId: number | null
  productId: number
  quantity: number
  unitCost?: number | null
  note?: string | null
}

export interface StockAdjustmentInput {
  branchId: number | null
  productId: number
  change: number
  note: string
}

export interface MinQuantityInput {
  branchId: number | null
  productId: number
  minQuantity: number
}

export interface StockMovementDto {
  id: number
  branchId: number
  productId: number
  productName: string
  type: StockMovementType
  quantity: number
  signedQuantity: number
  unitCost: number | null
  invoiceId: number | null
  invoiceCode: string | null
  note: string | null
  createdBy: number
  createdByName: string
  createdAt: string
  quantityAfter?: number | null
}

export interface StockMovementQuery extends PageQuery {
  branchId?: number
  productId: number
  type?: StockMovementType
  fromDate?: string
  toDate?: string
}

export interface ProductsGateway {
  create(input: CreateProductInput): Promise<ProductDto>
  update(id: number, input: UpdateProductInput): Promise<ProductDto>
  deactivate(id: number): Promise<ProductDto>
  activate(id: number): Promise<ProductDto>
}

export interface InventoriesGateway {
  list(query: InventoryQuery): Promise<PageResponse<InventoryRowDto>>
  summary(branchId?: number): Promise<InventorySummaryDto>
  importStock(input: StockImportInput): Promise<StockMovementDto>
  adjust(input: StockAdjustmentInput): Promise<StockMovementDto>
  setMinQuantity(input: MinQuantityInput): Promise<InventoryRowDto>
  movements(query: StockMovementQuery): Promise<PageResponse<StockMovementDto>>
}
