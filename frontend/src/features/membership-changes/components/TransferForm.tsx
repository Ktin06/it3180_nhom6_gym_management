import { Button, Input } from 'antd'
import type { FormEvent } from 'react'
import type { TransferInput } from '../types/membership-changes'

export function TransferForm({
  pending,
  onSubmit,
}: {
  pending: boolean
  onSubmit: (input: TransferInput) => Promise<boolean>
}) {
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending) return
    const form = event.currentTarget
    const data = new FormData(form)
    const saved = await onSubmit({
      fromMembershipId: Number(data.get('membershipId')),
      toMemberId: Number(data.get('memberId')),
    })
    if (saved) form.reset()
  }
  return (
    <form onSubmit={(event) => void submit(event)} aria-label="Yêu cầu chuyển nhượng" noValidate>
      <fieldset disabled={pending} className="membership-change-fields">
        <label>
          Mã gói chuyển
          <Input name="membershipId" type="number" min={1} required />
        </label>
        <label>
          Mã hội viên nhận
          <Input name="memberId" type="number" min={1} required />
        </label>
        <Button htmlType="submit" type="primary" loading={pending}>
          Tạo chuyển nhượng
        </Button>
      </fieldset>
    </form>
  )
}
