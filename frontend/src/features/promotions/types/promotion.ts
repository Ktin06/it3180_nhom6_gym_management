import type { PageQuery, Status } from '../../../services/list-types'

export type PromotionType = 'PERCENT' | 'FIXED'
export type PromotionDisplayStatus = 'RUNNING' | 'SCHEDULED' | 'EXPIRED' | 'USED_UP' | 'INACTIVE'

export interface PromotionFields {
  type: PromotionType
  value: number
  maxDiscount: number | null
  minAmount: number | null
  startAt: string
  endAt: string
  usageLimit: number | null
}

export interface CreatePromotionInput extends PromotionFields {
  code: string
  branchId?: number | null
}

export interface UpdatePromotionInput extends PromotionFields {
  version: number
}

export interface Promotion extends PromotionFields {
  id: number
  code: string
  usedCount: number
  remainingUses: number | null
  branchId: number | null
  branchName: string | null
  status: Status
  displayStatus: PromotionDisplayStatus
  version: number
  createdAt: string
  updatedAt: string
}

export interface PromotionQuery extends PageQuery {
  status?: PromotionDisplayStatus
  q?: string
  branchId?: number
}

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
