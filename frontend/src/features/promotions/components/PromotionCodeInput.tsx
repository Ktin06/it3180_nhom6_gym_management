import { Alert, Button, Flex, Input, Typography } from 'antd'
import { isAxiosError } from 'axios'
import { useId, useRef, useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { vndFormat } from '../../invoices/invoice-format'
import { promotionsApi } from '../api/promotions-api'
import type { InvoiceDiscountDto } from '../types/promotion'

interface PromotionCodeInputProps {
  invoiceId: number
  appliedCode?: string | null
  discount?: number
  disabled?: boolean
  onChange: (totals: InvoiceDiscountDto) => void
  onPendingChange?: (pending: boolean) => void
  onConflict?: (message: string) => void | Promise<void>
}

export function PromotionCodeInput({
  invoiceId,
  appliedCode,
  discount = 0,
  disabled,
  onChange,
  onPendingChange,
  onConflict,
}: PromotionCodeInputProps) {
  const inputId = useId()
  const errorId = `${inputId}-error`
  const [code, setCode] = useState('')
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string>()
  const inFlight = useRef(false)
  const trimmedCode = code.trim()
  const invalidLength = code.length > 50
  const cannotApply = !trimmedCode || invalidLength
  const feedback = invalidLength ? 'Mã giảm giá tối đa 50 ký tự.' : error

  async function updatePromotion() {
    if (disabled || inFlight.current || (!appliedCode && cannotApply)) return
    inFlight.current = true
    setPending(true)
    onPendingChange?.(true)
    setError(undefined)
    try {
      const totals = appliedCode
        ? await promotionsApi.remove(invoiceId)
        : await promotionsApi.apply(invoiceId, trimmedCode)
      setCode('')
      onChange(totals)
    } catch (cause) {
      const message = errorMessage(cause)
      if (onConflict && isAxiosError(cause) && cause.response?.status === 409) {
        await onConflict(message)
      } else {
        setError(message)
      }
    } finally {
      inFlight.current = false
      setPending(false)
      onPendingChange?.(false)
    }
  }

  return (
    <Flex vertical gap={8}>
      {appliedCode ? (
        <Flex align="center" wrap gap={8}>
          <Typography.Text aria-live="polite" style={{ overflowWrap: 'anywhere' }}>
            Đã áp mã {appliedCode}: −{vndFormat.format(discount)}
          </Typography.Text>
          <Button
            aria-label="Gỡ mã"
            aria-busy={pending}
            disabled={disabled || pending}
            loading={pending}
            onClick={() => void updatePromotion()}
          >
            Gỡ mã
          </Button>
        </Flex>
      ) : (
        <>
          <label htmlFor={inputId}>Mã giảm giá</label>
          <Flex wrap gap={8}>
            <Input
              id={inputId}
              placeholder="Nhập mã"
              value={code}
              disabled={disabled || pending}
              status={invalidLength ? 'error' : undefined}
              aria-invalid={invalidLength}
              aria-describedby={feedback ? errorId : undefined}
              style={{ flex: '1 1 140px', minWidth: 0 }}
              onChange={(event) => {
                setCode(event.target.value)
                setError(undefined)
              }}
              onPressEnter={(event) => {
                event.preventDefault()
                void updatePromotion()
              }}
            />
            <Button
              aria-label="Áp dụng"
              aria-busy={pending}
              disabled={disabled || pending || cannotApply}
              loading={pending}
              onClick={() => void updatePromotion()}
            >
              Áp dụng
            </Button>
          </Flex>
        </>
      )}
      {feedback && <Alert id={errorId} type="error" showIcon title={feedback} />}
    </Flex>
  )
}
