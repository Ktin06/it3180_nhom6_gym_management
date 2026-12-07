import { Button, Input } from 'antd'
import { useState, type FormEvent } from 'react'
import type { MemberSummary } from '../../members/types/member'
import type { HeldMembership } from '../../packages/types/sale'
import type { FreezeInput } from '../types/membership-changes'
import { MemberPicker } from './MemberPicker'
import { MembershipPicker } from './MembershipPicker'

export function FreezeForm({
  pending,
  onSubmit,
}: {
  pending: boolean
  onSubmit: (input: FreezeInput) => Promise<boolean>
}) {
  const [member, setMember] = useState<MemberSummary>()
  const [membership, setMembership] = useState<HeldMembership>()

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending || !membership) return
    const form = event.currentTarget
    const data = new FormData(form)
    const saved = await onSubmit({
      membershipId: membership.id,
      fromDate: String(data.get('fromDate') ?? ''),
      toDate: String(data.get('toDate') ?? ''),
      reason: String(data.get('reason') ?? '').trim(),
    })
    if (saved) {
      form.reset()
      setMember(undefined)
      setMembership(undefined)
    }
  }
  return (
    <form onSubmit={(event) => void submit(event)} aria-label="Yêu cầu bảo lưu" noValidate>
      <fieldset disabled={pending} className="membership-change-fields">
        <MemberPicker
          label="Hội viên bảo lưu"
          value={member}
          disabled={pending}
          onChange={(next) => {
            setMember(next)
            setMembership(undefined)
          }}
        />
        {member && (
          <MembershipPicker
            key={member.id}
            memberId={member.id}
            label="Gói bảo lưu"
            value={membership}
            onChange={setMembership}
            disabled={pending}
          />
        )}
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
        <Button htmlType="submit" type="primary" loading={pending} disabled={!membership}>
          Gửi yêu cầu bảo lưu
        </Button>
      </fieldset>
    </form>
  )
}
