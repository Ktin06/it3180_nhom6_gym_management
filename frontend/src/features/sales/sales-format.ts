import axios from 'axios'
import type { StockMovementType, StockStatus } from './types/sales'

export const MAX_JAVA_INT = 2_147_483_647

export const STOCK_STATUS_META: Record<StockStatus, { label: string; color: string }> = {
  OUT: { label: 'Hết hàng', color: 'red' },
  LOW: { label: 'Sắp hết', color: 'orange' },
  OK: { label: 'Còn hàng', color: 'green' },
}

export const MOVEMENT_TYPE_META: Record<StockMovementType, { label: string; color: string }> = {
  IN: { label: 'Nhập', color: 'green' },
  OUT: { label: 'Xuất bán', color: 'blue' },
  ADJUST: { label: 'Điều chỉnh', color: 'gold' },
}

export const vndFormat = new Intl.NumberFormat('vi-VN', {
  style: 'currency',
  currency: 'VND',
  maximumFractionDigits: 0,
})

const vnDateTimeFormat = new Intl.DateTimeFormat('vi-VN', {
  timeZone: 'Asia/Ho_Chi_Minh',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false,
})

export function formatVnDateTime(isoTimestamp: string): string {
  const date = new Date(isoTimestamp)
  return Number.isNaN(date.getTime()) ? isoTimestamp : vnDateTimeFormat.format(date)
}

export function formatSignedQuantity(signedQuantity: number): string {
  return signedQuantity > 0 ? `+${signedQuantity}` : String(signedQuantity)
}

export function computeStockStatus(quantity: number, minQuantity: number): StockStatus {
  if (quantity === 0) return 'OUT'
  if (quantity < minQuantity) return 'LOW'
  return 'OK'
}

export function parseIntegerInput(raw: string | undefined): number | null {
  const trimmed = raw?.trim() ?? ''
  if (!/^-?\d+$/.test(trimmed)) return null
  const parsed = Number(trimmed)
  return Number.isSafeInteger(parsed) && parsed <= MAX_JAVA_INT && parsed >= -MAX_JAVA_INT
    ? parsed
    : null
}

export function integerRangeRule(
  min: number,
  max: number,
  notIntegerMessage: string,
  outOfRangeMessage: string,
) {
  return {
    validator: (_: unknown, value: string | undefined) => {
      if (!value?.trim()) return Promise.resolve()
      const parsed = parseIntegerInput(value)
      if (parsed === null) return Promise.reject(new Error(notIntegerMessage))
      if (parsed < min || parsed > max) return Promise.reject(new Error(outOfRangeMessage))
      return Promise.resolve()
    },
  }
}

export function extractFieldErrors<T extends string>(
  cause: unknown,
  allowedFields: readonly T[],
): { name: T; errors: string[] }[] {
  if (!axios.isAxiosError(cause) || cause.response?.status !== 400) return []
  const errors: unknown = cause.response.data?.errors
  if (!errors || typeof errors !== 'object') return []
  return Object.entries(errors).flatMap(([name, value]) => {
    const field = allowedFields.find((candidate) => candidate === name)
    return field && typeof value === 'string' ? [{ name: field, errors: [value] }] : []
  })
}
