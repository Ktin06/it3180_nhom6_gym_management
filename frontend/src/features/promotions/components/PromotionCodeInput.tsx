import { Input } from 'antd'

interface PromotionCodeInputProps {
  value?: string
  onChange?: (code: string) => void
}

export function PromotionCodeInput({ value, onChange }: PromotionCodeInputProps) {
  return (
    <Input
      aria-label="Mã giảm giá"
      placeholder="Mã giảm giá"
      value={value}
      onChange={(event) => onChange?.(event.target.value)}
      disabled
    />
  )
}
