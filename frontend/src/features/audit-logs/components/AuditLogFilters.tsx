import { Alert, Button, Input } from 'antd'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { invoicesApi } from '../../invoices/api/invoices'
import { auditLogsApi } from '../api/audit-logs-api'
import { auditDateError, resolveAuditDates } from '../audit-dates'
import { actionLabels, auditActorLabel, entityLabels } from '../labels'
import type { AuditActor, AuditLogDates, AuditLogFilter } from '../types/audit-logs'

function sameDates(first: AuditLogDates, second: AuditLogDates) {
  return first.fromDate === second.fromDate && first.toDate === second.toDate
}

function AuditBranchFilter({
  value,
  onChange,
}: {
  value?: number
  onChange: (id?: number) => void
}) {
  const branches = useRemoteQuery(invoicesApi.branches, undefined)

  return (
    <div className="audit-log-filter">
      <label htmlFor="audit-log-branch">Chi nhánh</label>
      <select
        id="audit-log-branch"
        value={value ?? ''}
        disabled={branches.loading || Boolean(branches.error)}
        onChange={(event) => onChange(Number(event.target.value) || undefined)}
      >
        <option value="">{branches.loading ? 'Đang tải chi nhánh…' : 'Tất cả chi nhánh'}</option>
        {branches.data?.map(({ id, name }) => (
          <option key={id} value={id}>
            {name}
          </option>
        ))}
      </select>
      {Boolean(branches.error) && (
        <span className="audit-log-filter-message" role="status">
          {errorMessage(branches.error)}{' '}
          <Button type="link" size="small" onClick={branches.reload}>
            Tải lại chi nhánh
          </Button>
        </span>
      )}
    </div>
  )
}

export function AuditLogFilters({
  initial,
  showBranch,
  onApply,
}: {
  initial: AuditLogDates
  showBranch: boolean
  onApply: (filter: AuditLogFilter) => void
}) {
  const [draft, setDraft] = useState<AuditLogFilter>(initial)
  const [dateError, setDateError] = useState<string>()
  const [validation, setValidation] = useState<string>()
  const [selectedActor, setSelectedActor] = useState<AuditActor>()
  const pendingFilter = useRef<AuditLogFilter | undefined>(undefined)
  const actors = useRemoteQuery(auditLogsApi.actors, initial)
  const { query: actorDates, data: actorList, loading: loadingActors } = actors

  // Chỉ bỏ lựa chọn sau khi đã tải thành công danh sách của khoảng đang chọn.
  if (
    !dateError &&
    selectedActor &&
    actorList?.every((actor) => actor.userId !== selectedActor.userId)
  ) {
    setSelectedActor(undefined)
  }
  const actorOptions = actorList ?? (selectedActor ? [selectedActor] : [])
  const checkingActor = !dateError && selectedActor !== undefined && loadingActors

  // Khi khoảng ngày đổi lúc bấm lọc, chờ danh sách mới trước khi quyết định giữ người đã chọn.
  useEffect(() => {
    const filter = pendingFilter.current
    if (!filter || loadingActors || !sameDates(filter, actorDates)) return

    pendingFilter.current = undefined
    const actorMissing = actorList?.every((actor) => actor.userId !== filter.userId)
    onApply(actorMissing ? { ...filter, userId: undefined } : filter)
  }, [actorDates, actorList, loadingActors, onApply])

  function changeDate(field: keyof AuditLogDates, value: string) {
    pendingFilter.current = undefined
    const nextDraft = { ...draft, [field]: value }
    const dates = resolveAuditDates(nextDraft)
    const error = auditDateError(dates)
    setDraft(nextDraft)
    setDateError(error)
    setValidation(undefined)
    if (!error && !sameDates(dates, actorDates)) {
      actors.changeQuery(dates)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    pendingFilter.current = undefined

    // Ngày mặc định phải theo thời điểm bấm, kể cả khi màn đã mở qua nửa đêm.
    const dates = resolveAuditDates(draft)
    const error = auditDateError(dates)
    setDateError(error)
    setValidation(error)
    if (error) return

    const newActorRange = !sameDates(dates, actorDates)
    const filter = { ...draft, ...dates, userId: selectedActor?.userId }
    if (newActorRange) actors.changeQuery(dates)
    if (selectedActor && (newActorRange || loadingActors)) {
      pendingFilter.current = filter
    } else {
      onApply(filter)
    }
  }

  return (
    <form className="audit-log-filters" onSubmit={submit} aria-label="Bộ lọc nhật ký" noValidate>
      <label className="audit-log-filter">
        Từ ngày
        <Input
          type="date"
          value={draft.fromDate}
          onChange={(event) => changeDate('fromDate', event.target.value)}
        />
      </label>
      <label className="audit-log-filter">
        Đến ngày
        <Input
          type="date"
          value={draft.toDate}
          onChange={(event) => changeDate('toDate', event.target.value)}
        />
      </label>
      <label className="audit-log-filter">
        Người thao tác
        <select
          value={selectedActor?.userId ?? ''}
          disabled={actors.loading || Boolean(actors.error) || Boolean(dateError)}
          onChange={(event) =>
            setSelectedActor(
              actorOptions.find(({ userId }) => userId === Number(event.target.value)),
            )
          }
        >
          <option value="">
            {actors.loading ? 'Đang tải người thao tác…' : 'Tất cả người thao tác'}
          </option>
          {actorOptions.map(({ userId, name, role }) => (
            <option key={userId} value={userId}>
              {auditActorLabel(name, role)}
            </option>
          ))}
        </select>
      </label>
      <label className="audit-log-filter">
        Bảng dữ liệu
        <select
          value={draft.entity ?? ''}
          onChange={(event) => setDraft({ ...draft, entity: event.target.value || undefined })}
        >
          <option value="">Tất cả bảng</option>
          {Array.from(entityLabels, ([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </label>
      <label className="audit-log-filter">
        Hành động
        <select
          value={draft.action ?? ''}
          onChange={(event) => setDraft({ ...draft, action: event.target.value || undefined })}
        >
          <option value="">Tất cả hành động</option>
          {Array.from(actionLabels, ([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </select>
      </label>
      {showBranch && (
        <AuditBranchFilter
          value={draft.branchId}
          onChange={(branchId) => setDraft({ ...draft, branchId })}
        />
      )}
      <Button type="primary" htmlType="submit" disabled={checkingActor} loading={checkingActor}>
        Áp dụng bộ lọc
      </Button>
      {validation && (
        <Alert className="audit-log-filter-message" type="error" showIcon title={validation} />
      )}
      {Boolean(actors.error) && !dateError && (
        <Alert
          className="audit-log-filter-message"
          type="warning"
          title={`Không tải được người thao tác. ${errorMessage(actors.error)}`}
          action={
            <Button size="small" onClick={actors.reload}>
              Thử lại
            </Button>
          }
        />
      )}
    </form>
  )
}
