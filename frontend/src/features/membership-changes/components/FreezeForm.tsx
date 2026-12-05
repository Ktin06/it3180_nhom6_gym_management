import { Button, Input } from 'antd'
import type { FormEvent } from 'react'
import type { FreezeInput } from '../types/membership-changes'

export function FreezeForm({
  pending,
  onSubmit,
}: {
  pending: boolean
  onSubmit: (input: FreezeInput) => Promise<boolean>
}) {
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const form = event.currentTarget
    const data = new FormData(form)
    const saved = await onSubmit({
      membershipId: Number(data.get('membershipId')),
      fromDate: String(data.get('fromDate')),
      toDate: String(data.get('toDate')),
      reason: String(data.get('reason')).trim(),
    })
    if (saved) form.reset()
  }
  return (
    <form onSubmit={(event) => void submit(event)} aria-label="Yêu cầu bảo lưu" noValidate>
      <fieldset disabled={pending} className="membership-change-fields">
        <label>
          Mã gói hội viên
          <Input name="membershipId" type="number" min={1} required />
        </label>
        <label>
          Từ ngày
          <Input name="fromDate" type="date" required />
        </label>
        <label>
          Đến ngày
          <Input name="toDate" type="date" required />
        </label>
        <label>
          Lý do
          <Input.TextArea name="reason" maxLength={500} rows={2} />
        </label>
        <Button htmlType="submit" type="primary" loading={pending}>
          Gửi yêu cầu bảo lưu
        </Button>
      </fieldset>
    </form>
  )
}
