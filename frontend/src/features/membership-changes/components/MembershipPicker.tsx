import { Button } from 'antd'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { packageSalesApi } from '../../packages/api/package-sales'
import type { HeldMembership } from '../../packages/types/sale'
import { trainerApiDetailMessage } from '../../trainer/api/trainer-api'
import { membershipLabel } from '../labels'

export function MembershipPicker({
  memberId,
  label,
  value,
  onChange,
  disabled,
}: {
  memberId: number
  label: string
  value?: HeldMembership
  onChange: (membership: HeldMembership | undefined) => void
  disabled: boolean
}) {
  const memberships = useRemoteQuery(packageSalesApi.listMemberships, memberId)
  const options = memberships.data?.filter((membership) => membership.status === 'ACTIVE') ?? []
  return (
    <div className="membership-change-picker">
      <label>
        {label}
        <select
          value={value?.id ?? ''}
          disabled={disabled || !options.length}
          onChange={(event) =>
            onChange(options.find((membership) => String(membership.id) === event.target.value))
          }
        >
          <option value="">
            {memberships.loading
              ? 'Đang tải gói tập…'
              : options.length
                ? 'Chọn gói tập'
                : 'Không có gói đang sử dụng'}
          </option>
          {options.map((membership) => (
            <option key={membership.id} value={membership.id}>
              {membershipLabel(membership)}
            </option>
          ))}
        </select>
      </label>
      {Boolean(memberships.error) && (
        <div role="alert">
          {trainerApiDetailMessage(memberships.error)}{' '}
          <Button disabled={disabled} onClick={memberships.reload}>
            Thử tải lại gói
          </Button>
        </div>
      )}
    </div>
  )
}
