import { Button } from 'antd'
import { useState, type FormEvent } from 'react'
import type { MemberSummary } from '../../members/types/member'
import type { HeldMembership } from '../../packages/types/sale'
import { membershipLabel } from '../labels'
import { MemberPicker } from './MemberPicker'
import { MembershipPicker } from './MembershipPicker'

export function TransferForm({
  pending,
  onSubmit,
}: {
  pending: boolean
  onSubmit: (membership: HeldMembership, recipient: MemberSummary) => Promise<boolean>
}) {
  const [sender, setSender] = useState<MemberSummary>()
  const [membership, setMembership] = useState<HeldMembership>()
  const [recipient, setRecipient] = useState<MemberSummary>()
  const ready = Boolean(membership && recipient && recipient.id !== sender?.id)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (pending || !ready || !membership || !recipient) return
    if (await onSubmit(membership, recipient)) {
      setSender(undefined)
      setMembership(undefined)
      setRecipient(undefined)
    }
  }
  return (
    <form onSubmit={(event) => void submit(event)} aria-label="Yêu cầu chuyển nhượng" noValidate>
      <fieldset disabled={pending} className="membership-change-fields">
        <MemberPicker
          label="Hội viên chuyển"
          value={sender}
          disabled={pending}
          onChange={(next) => {
            setSender(next)
            setMembership(undefined)
            if (next && next.id === recipient?.id) setRecipient(undefined)
          }}
        />
        {sender && (
          <MembershipPicker
            key={sender.id}
            memberId={sender.id}
            label="Gói chuyển nhượng"
            value={membership}
            onChange={setMembership}
            disabled={pending}
          />
        )}
        <MemberPicker
          label="Hội viên nhận"
          value={recipient}
          onChange={setRecipient}
          disabled={pending}
          activeOnly
          excludeId={sender?.id}
        />
        <Button htmlType="submit" type="primary" loading={pending} disabled={!ready}>
          Tạo chuyển nhượng
        </Button>
        {membership && recipient && (
          <p className="membership-change-summary">
            Chuyển {membershipLabel(membership)} cho {recipient.fullName} ({recipient.memberCode}).
          </p>
        )}
      </fieldset>
    </form>
  )
}
