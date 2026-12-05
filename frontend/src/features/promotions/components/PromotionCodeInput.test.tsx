import { act, fireEvent, render, screen } from '@testing-library/react'
import { AxiosError, AxiosHeaders } from 'axios'
import { useState } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { PromotionCodeInput } from './PromotionCodeInput'

const applied = {
  invoiceId: 88,
  invoiceCode: 'HD000088',
  status: 'PENDING',
  promotionId: 7,
  promotionCode: 'HE2026',
  subtotal: 2_000_000,
  discount: 150_000,
  total: 1_850_000,
  items: [
    {
      id: 120,
      itemType: 'PACKAGE',
      description: 'Gói PT',
      amount: 2_000_000,
      discountAmount: 150_000,
    },
  ],
} as const
const removed = {
  ...applied,
  promotionId: null,
  promotionCode: null,
  discount: 0,
  total: applied.subtotal,
  items: [{ ...applied.items[0], discountAmount: 0 }],
}

afterEach(() => vi.restoreAllMocks())

function changeCode(value: string) {
  fireEvent.change(screen.getByRole('textbox', { name: 'Mã giảm giá' }), { target: { value } })
}

describe('ô áp và gỡ mã giảm giá M-14b', () => {
  it('TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do server trả, khóa nút khi đang gửi', async () => {
    let resolve!: (response: { data: typeof applied }) => void
    const post = vi.spyOn(http, 'post').mockReturnValue(
      new Promise<{ data: typeof applied }>((done) => {
        resolve = done
      }),
    )
    const onChange = vi.fn()
    render(<PromotionCodeInput invoiceId={88} onChange={onChange} />)

    const apply = screen.getByRole('button', { name: 'Áp dụng' })
    expect(apply).toBeDisabled()
    changeCode(' he2026 ')
    fireEvent.click(apply)
    expect(post).toHaveBeenCalledExactlyOnceWith('/invoices/88/promotion', { code: 'he2026' })
    expect(apply).toBeDisabled()
    expect(screen.getByRole('textbox', { name: 'Mã giảm giá' })).toBeDisabled()
    fireEvent.click(apply)
    expect(post).toHaveBeenCalledTimes(1)

    await act(async () => resolve({ data: applied }))
    expect(onChange).toHaveBeenCalledExactlyOnceWith(applied)
    expect(apply).toBeDisabled()
  })

  it('TC-F14.4.1-06b: hiện nguyên văn lỗi 422 và cho gửi lại mã', async () => {
    const detail = 'Mã khuyến mãi đã hết hạn.'
    const error = new AxiosError('Unprocessable Content')
    error.response = {
      status: 422,
      data: { detail },
      statusText: 'Unprocessable Content',
      headers: {},
      config: { headers: new AxiosHeaders() },
    }
    vi.spyOn(http, 'post').mockRejectedValueOnce(error)
    const onChange = vi.fn()
    render(<PromotionCodeInput invoiceId={88} onChange={onChange} />)

    changeCode('HETHAN')
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng' }))
    expect(await screen.findByText(detail)).toBeInTheDocument()
    expect(screen.getByRole('textbox', { name: 'Mã giảm giá' })).toHaveValue('HETHAN')
    expect(screen.getByRole('button', { name: 'Áp dụng' })).toBeEnabled()
    expect(onChange).not.toHaveBeenCalled()
  })

  it('TC-F14.4.1-16c: báo lỗi mã dài 51 ký tự tính cả khoảng trắng và giữ nguyên nội dung', async () => {
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: applied })
    render(<PromotionCodeInput invoiceId={88} onChange={vi.fn()} />)
    const input = screen.getByRole('textbox', { name: 'Mã giảm giá' })
    const apply = screen.getByRole('button', { name: 'Áp dụng' })
    const valid = ` ${'A'.repeat(49)}`
    const invalid = `${valid} `

    expect(input).not.toHaveAttribute('maxlength')
    changeCode(invalid)
    expect(input).toHaveValue(invalid)
    expect(screen.getByText('Mã giảm giá tối đa 50 ký tự.')).toBeInTheDocument()
    expect(apply).toBeDisabled()
    fireEvent.click(apply)
    fireEvent.keyDown(input, { key: 'Enter', code: 'Enter' })
    expect(post).not.toHaveBeenCalled()

    changeCode(valid)
    expect(screen.queryByText('Mã giảm giá tối đa 50 ký tự.')).not.toBeInTheDocument()
    await act(async () => fireEvent.click(apply))
    expect(post).toHaveBeenCalledExactlyOnceWith('/invoices/88/promotion', { code: valid.trim() })
  })

  it('TC-F14.5.1-01b: gỡ mã theo hóa đơn và cập nhật tổng từ phản hồi', async () => {
    const remove = vi.spyOn(http, 'delete').mockResolvedValue({ data: removed })
    const onChange = vi.fn()
    function ControlledInput() {
      const [code, setCode] = useState<string | null>(applied.promotionCode)
      return (
        <PromotionCodeInput
          invoiceId={88}
          appliedCode={code}
          discount={applied.discount}
          onChange={(result) => {
            onChange(result)
            setCode(result.promotionCode)
          }}
        />
      )
    }
    render(<ControlledInput />)
    expect(screen.getByText(/Đã áp mã HE2026: −150\.000/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Gỡ mã' }))

    expect(await screen.findByRole('textbox', { name: 'Mã giảm giá' })).toBeInTheDocument()
    expect(remove).toHaveBeenCalledExactlyOnceWith('/invoices/88/promotion')
    expect(onChange).toHaveBeenCalledExactlyOnceWith(removed)
  })
})
