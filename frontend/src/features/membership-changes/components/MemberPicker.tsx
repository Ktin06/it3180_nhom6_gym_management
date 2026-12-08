import { Button, Input } from 'antd'
import { useId, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { membersApi } from '../../members/api/members'
import type { MemberSummary } from '../../members/types/member'
import { trainerApiDetailMessage } from '../../trainer/api/trainer-api'

const page = { page: 0, size: 20 }

async function findMembers(keyword: string) {
  return keyword ? (await membersApi.list({ ...page, keyword })).content : []
}

async function findActiveMembers(keyword: string) {
  return keyword ? (await membersApi.list({ ...page, keyword, status: 'ACTIVE' })).content : []
}

export function MemberPicker({
  label,
  value,
  onChange,
  disabled,
  activeOnly = false,
  excludeId,
}: {
  label: string
  value?: MemberSummary
  onChange: (member: MemberSummary | undefined) => void
  disabled: boolean
  activeOnly?: boolean
  excludeId?: number
}) {
  const id = useId()
  const [keyword, setKeyword] = useState('')
  const search = useRemoteQuery<string, MemberSummary[]>(
    activeOnly ? findActiveMembers : findMembers,
    '',
  )
  const term = keyword.trim()
  const showingResults = term !== '' && term === search.query
  const options = showingResults
    ? search.data?.filter((member) => member.id !== excludeId)
    : undefined

  function submitSearch() {
    if (!term || disabled) return
    onChange(undefined)
    search.changeQuery(term)
  }

  return (
    <div className="membership-change-picker">
      <label htmlFor={id}>Tìm {label.toLowerCase()}</label>
      <div className="membership-change-search">
        <Input
          id={id}
          value={keyword}
          placeholder="Mã HV, số điện thoại hoặc tên"
          disabled={disabled}
          onChange={(event) => {
            setKeyword(event.target.value)
            onChange(undefined)
          }}
          onKeyDown={(event) => {
            if (event.key !== 'Enter' || event.nativeEvent.isComposing) return
            event.preventDefault()
            submitSearch()
          }}
        />
        <Button
          aria-label={`Tìm ${label.toLowerCase()}`}
          disabled={disabled || !term}
          loading={showingResults && search.loading}
          onClick={submitSearch}
        >
          Tìm
        </Button>
      </div>
      {showingResults && Boolean(search.error) && (
        <span role="alert">{trainerApiDetailMessage(search.error)}</span>
      )}
      {options && (
        <label>
          {label}
          <select
            value={value?.id ?? ''}
            disabled={disabled || !options.length}
            onChange={(event) =>
              onChange(options.find((member) => String(member.id) === event.target.value))
            }
          >
            <option value="">{options.length ? 'Chọn hội viên' : 'Không tìm thấy hội viên'}</option>
            {options.map((member) => (
              <option key={member.id} value={member.id}>
                {member.fullName} · {member.memberCode} · {member.phone}
              </option>
            ))}
          </select>
        </label>
      )}
    </div>
  )
}
