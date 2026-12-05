import { computeStockStatus } from '../sales-format'
import type {
  InventoriesGateway,
  InventoryRowDto,
  ProductDto,
  ProductsGateway,
  StockMovementDto,
  StockStatus,
} from '../types/sales'

interface InventoryCell {
  quantity: number
  minQuantity: number
}

const STOCK_ORDER: Record<StockStatus, number> = { OUT: 0, LOW: 1, OK: 2 }

function normalizeDateKey(isoTimestamp: string): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' }).format(
    new Date(isoTimestamp),
  )
}

function initialProducts(): ProductDto[] {
  const ts = '2026-12-01T02:00:00Z'
  return [
    {
      id: 1,
      sku: 'NUOC-SUOI-500',
      name: 'Nước suối 500ml',
      unit: 'chai',
      price: 10000,
      status: 'ACTIVE',
      createdAt: ts,
      updatedAt: ts,
    },
    {
      id: 2,
      sku: 'GANG-TAY',
      name: 'Găng tay',
      unit: 'đôi',
      price: 150000,
      status: 'ACTIVE',
      createdAt: ts,
      updatedAt: ts,
    },
    {
      id: 3,
      sku: 'KHAN',
      name: 'Khăn tập',
      unit: 'cái',
      price: 50000,
      status: 'ACTIVE',
      createdAt: ts,
      updatedAt: ts,
    },
    {
      id: 4,
      sku: 'BANH-PROTEIN',
      name: 'Bánh protein',
      unit: 'thanh',
      price: 45000,
      status: 'INACTIVE',
      createdAt: ts,
      updatedAt: ts,
    },
  ]
}

function initialStocks(): Record<string, InventoryCell> {
  return {
    '1:1': { quantity: 20, minQuantity: 24 },
    '1:2': { quantity: 5, minQuantity: 2 },
    '1:3': { quantity: 0, minQuantity: 0 },
    '1:4': { quantity: 3, minQuantity: 5 },
    '2:1': { quantity: 50, minQuantity: 10 },
    '2:2': { quantity: 12, minQuantity: 5 },
  }
}

function initialMovements(): StockMovementDto[] {
  return [
    {
      id: 103,
      branchId: 1,
      productId: 1,
      productName: 'Nước suối 500ml',
      type: 'ADJUST',
      quantity: -2,
      signedQuantity: -2,
      unitCost: null,
      invoiceId: null,
      invoiceCode: null,
      note: 'Vỡ 2 chai',
      createdBy: 2,
      createdByName: 'Nguyễn Văn Quản',
      createdAt: '2026-12-02T09:00:00Z',
    },
    {
      id: 102,
      branchId: 1,
      productId: 1,
      productName: 'Nước suối 500ml',
      type: 'OUT',
      quantity: 3,
      signedQuantity: -3,
      unitCost: null,
      invoiceId: 120,
      invoiceCode: 'HD000120',
      note: null,
      createdBy: 3,
      createdByName: 'Lê Thị Lễ Tân',
      createdAt: '2026-12-02T04:30:00Z',
    },
    {
      id: 101,
      branchId: 1,
      productId: 1,
      productName: 'Nước suối 500ml',
      type: 'IN',
      quantity: 48,
      signedQuantity: 48,
      unitCost: 6000,
      invoiceId: null,
      invoiceCode: null,
      note: 'Nhập lô đầu tháng',
      createdBy: 2,
      createdByName: 'Nguyễn Văn Quản',
      createdAt: '2026-12-01T02:00:00Z',
    },
  ]
}

export function createMockSalesApi(): {
  products: ProductsGateway
  inventories: InventoriesGateway
} {
  const productRows = initialProducts()
  const stocks = initialStocks()
  const movements = initialMovements()
  let nextProductId = 5
  let nextMovementId = 104

  function stockKey(branchId: number, productId: number) {
    return `${branchId}:${productId}`
  }

  function resolveBranch(branchId: number | null | undefined) {
    return branchId ?? 1
  }

  function toInventoryRow(branchId: number, product: ProductDto): InventoryRowDto {
    const cell = stocks[stockKey(branchId, product.id)] ?? { quantity: 0, minQuantity: 0 }
    return {
      productId: product.id,
      sku: product.sku,
      name: product.name,
      unit: product.unit,
      price: product.price,
      productStatus: product.status,
      branchId,
      quantity: cell.quantity,
      minQuantity: cell.minQuantity,
      stockStatus: computeStockStatus(cell.quantity, cell.minQuantity),
    }
  }

  function requireProduct(id: number): ProductDto {
    const found = productRows.find((row) => row.id === id)
    if (!found) throw new Error('Sản phẩm không tồn tại trên hệ thống.')
    return found
  }

  const products: ProductsGateway = {
    async create(input) {
      const normalizedSku = input.sku.trim().toUpperCase()
      if (productRows.some((p) => p.sku === normalizedSku)) {
        throw new Error('Mã hàng đã tồn tại.')
      }
      const now = new Date().toISOString()
      const created: ProductDto = {
        id: nextProductId++,
        sku: normalizedSku,
        name: input.name.trim(),
        unit: input.unit?.trim() || null,
        price: input.price,
        status: 'ACTIVE',
        createdAt: now,
        updatedAt: now,
      }
      productRows.push(created)
      return { ...created }
    },
    async update(id, input) {
      const found = requireProduct(id)
      found.name = input.name.trim()
      found.unit = input.unit?.trim() || null
      found.price = input.price
      found.updatedAt = new Date().toISOString()
      return { ...found }
    },
    async deactivate(id) {
      const found = requireProduct(id)
      if (found.status === 'INACTIVE') throw new Error('Sản phẩm đã ở trạng thái này.')
      found.status = 'INACTIVE'
      found.updatedAt = new Date().toISOString()
      return { ...found }
    },
    async activate(id) {
      const found = requireProduct(id)
      if (found.status === 'ACTIVE') throw new Error('Sản phẩm đã ở trạng thái này.')
      found.status = 'ACTIVE'
      found.updatedAt = new Date().toISOString()
      return { ...found }
    },
  }

  const inventories: InventoriesGateway = {
    async list(query) {
      const branchId = resolveBranch(query.branchId)
      const q = query.q?.trim().toLowerCase() ?? ''
      const rows = productRows
        .map((product) => toInventoryRow(branchId, product))
        .filter((row) => !query.productStatus || row.productStatus === query.productStatus)
        .filter(
          (row) => !query.stockStatus?.length || query.stockStatus.includes(row.stockStatus),
        )
        .filter(
          (row) =>
            !q || row.sku.toLowerCase().includes(q) || row.name.toLowerCase().includes(q),
        )
        .sort(
          (a, b) =>
            STOCK_ORDER[a.stockStatus] - STOCK_ORDER[b.stockStatus] ||
            a.name.localeCompare(b.name, 'vi'),
        )
      const start = query.page * query.size
      return {
        content: rows.slice(start, start + query.size),
        page: query.page,
        size: query.size,
        totalElements: rows.length,
        totalPages: Math.max(1, Math.ceil(rows.length / query.size)),
      }
    },
    async summary(branchId) {
      const targetBranch = resolveBranch(branchId)
      const activeRows = productRows
        .filter((p) => p.status === 'ACTIVE')
        .map((p) => toInventoryRow(targetBranch, p))
      const lowCount = activeRows.filter((r) => r.stockStatus === 'LOW').length
      const outCount = activeRows.filter((r) => r.stockStatus === 'OUT').length
      return {
        branchId: targetBranch,
        lowCount,
        outCount,
        needRestockCount: lowCount + outCount,
      }
    },
    async importStock(input) {
      const product = requireProduct(input.productId)
      if (product.status !== 'ACTIVE') {
        throw new Error('Sản phẩm đã ngừng bán, không nhập thêm hàng.')
      }
      const branchId = resolveBranch(input.branchId)
      const key = stockKey(branchId, product.id)
      const cell = stocks[key] ?? { quantity: 0, minQuantity: 0 }
      cell.quantity += input.quantity
      stocks[key] = cell
      const movement: StockMovementDto = {
        id: nextMovementId++,
        branchId,
        productId: product.id,
        productName: product.name,
        type: 'IN',
        quantity: input.quantity,
        signedQuantity: input.quantity,
        unitCost: input.unitCost ?? null,
        invoiceId: null,
        invoiceCode: null,
        note: input.note?.trim() || null,
        createdBy: 2,
        createdByName: 'Nguyễn Văn Quản',
        createdAt: new Date().toISOString(),
        quantityAfter: cell.quantity,
      }
      movements.unshift(movement)
      return { ...movement }
    },
    async adjust(input) {
      const product = requireProduct(input.productId)
      const branchId = resolveBranch(input.branchId)
      const key = stockKey(branchId, product.id)
      const cell = stocks[key] ?? { quantity: 0, minQuantity: 0 }
      if (cell.quantity + input.change < 0) {
        throw new Error(`Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: ${cell.quantity}.`)
      }
      cell.quantity += input.change
      stocks[key] = cell
      const movement: StockMovementDto = {
        id: nextMovementId++,
        branchId,
        productId: product.id,
        productName: product.name,
        type: 'ADJUST',
        quantity: input.change,
        signedQuantity: input.change,
        unitCost: null,
        invoiceId: null,
        invoiceCode: null,
        note: input.note.trim(),
        createdBy: 2,
        createdByName: 'Nguyễn Văn Quản',
        createdAt: new Date().toISOString(),
        quantityAfter: cell.quantity,
      }
      movements.unshift(movement)
      return { ...movement }
    },
    async setMinQuantity(input) {
      const product = requireProduct(input.productId)
      const branchId = resolveBranch(input.branchId)
      const key = stockKey(branchId, product.id)
      const cell = stocks[key] ?? { quantity: 0, minQuantity: 0 }
      cell.minQuantity = input.minQuantity
      stocks[key] = cell
      return toInventoryRow(branchId, product)
    },
    async movements(query) {
      const branchId = resolveBranch(query.branchId)
      const rows = movements
        .filter((m) => m.branchId === branchId && m.productId === query.productId)
        .filter((m) => !query.type || m.type === query.type)
        .filter((m) => {
          const day = normalizeDateKey(m.createdAt)
          if (query.fromDate && day < query.fromDate) return false
          if (query.toDate && day > query.toDate) return false
          return true
        })
      const start = query.page * query.size
      return {
        content: rows.slice(start, start + query.size),
        page: query.page,
        size: query.size,
        totalElements: rows.length,
        totalPages: Math.max(1, Math.ceil(rows.length / query.size)),
      }
    },
  }

  return { products, inventories }
}

const defaultMock = createMockSalesApi()
export const mockProductsApi: ProductsGateway = defaultMock.products
export const mockInventoriesApi: InventoriesGateway = defaultMock.inventories
