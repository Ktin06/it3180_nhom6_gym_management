import { Alert, Button, Card, Empty, Input, Select, Skeleton, Space, Typography } from 'antd'
import { type FormEvent, useCallback, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { trainerApiDetailMessage, trainerApiFieldErrors } from '../api/trainer-api'
import { addIsoDays, formatVnDate, formatVnDateTime, vnDateIso } from '../trainer-time'
import type {
  PtSessionScheduleItem,
  TrainerStudentsGateway,
  WorkoutLog,
  WorkoutLogInput,
} from '../types/trainer'

const RECENT_LOG_DAYS = 30

function sortWorkoutLogsNewestFirst(logs: WorkoutLog[]): WorkoutLog[] {
  return [...logs].sort((a, b) => {
    if (a.loggedAt !== b.loggedAt) return b.loggedAt.localeCompare(a.loggedAt)
    if (a.createdAt !== b.createdAt) return b.createdAt.localeCompare(a.createdAt)
    return b.id - a.id
  })
}

function formatVolume(sets: number | null, reps: number | null): string | null {
  if (sets !== null && reps !== null) return `${sets} hiệp × ${reps} lần`
  if (sets !== null) return `${sets} hiệp`
  if (reps !== null) return `${reps} lần`
  return null
}

interface WorkoutLogsTabProps {
  memberId: number
  donePtSessions: PtSessionScheduleItem[]
  api: Pick<TrainerStudentsGateway, 'createWorkoutLog' | 'getProgress'>
  now: () => Date
}

export function WorkoutLogsTab({ memberId, donePtSessions, api, now }: WorkoutLogsTabProps) {
  const loadLogs = useCallback(
    async (id: number) => {
      const to = vnDateIso(now())
      const from = addIsoDays(to, -(RECENT_LOG_DAYS - 1))
      const response = await api.getProgress(id, { from, to })
      return sortWorkoutLogsNewestFirst(response.workoutLogs)
    },
    [api, now],
  )
  const logsQuery = useRemoteQuery(loadLogs, memberId)

  const [ptSessionId, setPtSessionId] = useState<number | undefined>()
  const [loggedAt, setLoggedAt] = useState(() => vnDateIso(now()))
  const [exercise, setExercise] = useState('')
  const [sets, setSets] = useState('')
  const [reps, setReps] = useState('')
  const [weight, setWeight] = useState('')
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string>()
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [successText, setSuccessText] = useState<string>()

  function handleSelectSession(value: number | undefined) {
    setPtSessionId(value)
    if (value !== undefined) {
      const matched = donePtSessions.find((s) => s.id === value)
      if (matched) {
        setLoggedAt(vnDateIso(new Date(matched.startAt)))
      }
    }
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSaving(true)
    setFormError(undefined)
    setFieldErrors({})
    setSuccessText(undefined)

    const payload: WorkoutLogInput = {
      ptSessionId: ptSessionId ?? null,
      loggedAt,
      exercise: exercise.trim(),
      sets: sets.trim() ? Number(sets) : null,
      reps: reps.trim() ? Number(reps) : null,
      weight: weight.trim() ? Number(weight) : null,
    }

    try {
      await api.createWorkoutLog(memberId, payload)
      setExercise('')
      setSets('')
      setReps('')
      setWeight('')
      setSuccessText('Đã ghi nhận nhật ký tập.')
      logsQuery.reload()
    } catch (cause) {
      const errors = trainerApiFieldErrors(cause)
      if (Object.keys(errors).length > 0) {
        setFieldErrors(errors)
      } else {
        setFormError(trainerApiDetailMessage(cause))
      }
    } finally {
      setSaving(false)
    }
  }

  return (
    <Space orientation="vertical" size={16} style={{ width: '100%' }}>
      <Card size="small" title="Thêm nhật ký tập">
        <form onSubmit={(e) => void handleSubmit(e)} noValidate>
          <Space orientation="vertical" size={12} style={{ width: '100%' }}>
            {successText && (
              <Alert
                type="success"
                showIcon
                closable
                onClose={() => setSuccessText(undefined)}
                title={successText}
              />
            )}
            {formError && <Alert type="error" showIcon title={formError} />}

            {donePtSessions.length > 0 && (
              <div>
                <label
                  htmlFor={`log-pt-session-${memberId}`}
                  style={{ display: 'block', marginBottom: 4 }}
                >
                  Buổi PT đã xác nhận (tùy chọn)
                </label>
                <Select
                  id={`log-pt-session-${memberId}`}
                  allowClear
                  style={{ width: '100%' }}
                  placeholder="Không gắn buổi PT cụ thể"
                  value={ptSessionId}
                  disabled={saving}
                  status={fieldErrors.ptSessionId ? 'error' : undefined}
                  options={donePtSessions.map((session) => ({
                    value: session.id,
                    label: `Buổi #${session.id} · ${formatVnDateTime(session.startAt)}`,
                  }))}
                  onChange={(val: number | undefined) => handleSelectSession(val)}
                />
                {fieldErrors.ptSessionId && (
                  <div className="trainer-field-error">{fieldErrors.ptSessionId}</div>
                )}
              </div>
            )}

            <div className="feature-form-grid">
              <div>
                <label
                  htmlFor={`log-date-${memberId}`}
                  style={{ display: 'block', marginBottom: 4 }}
                >
                  Ngày tập
                </label>
                <Input
                  id={`log-date-${memberId}`}
                  type="date"
                  value={loggedAt}
                  disabled={saving}
                  status={fieldErrors.loggedAt ? 'error' : undefined}
                  onChange={(e) => setLoggedAt(e.target.value)}
                />
                {fieldErrors.loggedAt && (
                  <div className="trainer-field-error">{fieldErrors.loggedAt}</div>
                )}
              </div>

              <div>
                <label
                  htmlFor={`log-exercise-${memberId}`}
                  style={{ display: 'block', marginBottom: 4 }}
                >
                  Tên bài tập
                </label>
                <Input
                  id={`log-exercise-${memberId}`}
                  value={exercise}
                  maxLength={100}
                  disabled={saving}
                  placeholder="Ví dụ: Squat"
                  status={fieldErrors.exercise ? 'error' : undefined}
                  onChange={(e) => setExercise(e.target.value)}
                />
                {fieldErrors.exercise && (
                  <div className="trainer-field-error">{fieldErrors.exercise}</div>
                )}
              </div>
            </div>

            <div className="feature-form-grid">
              <div>
                <label
                  htmlFor={`log-sets-${memberId}`}
                  style={{ display: 'block', marginBottom: 4 }}
                >
                  Số hiệp (tùy chọn)
                </label>
                <Input
                  id={`log-sets-${memberId}`}
                  type="number"
                  min={1}
                  max={100}
                  value={sets}
                  disabled={saving}
                  status={fieldErrors.sets ? 'error' : undefined}
                  onChange={(e) => setSets(e.target.value)}
                />
                {fieldErrors.sets && <div className="trainer-field-error">{fieldErrors.sets}</div>}
              </div>

              <div>
                <label
                  htmlFor={`log-reps-${memberId}`}
                  style={{ display: 'block', marginBottom: 4 }}
                >
                  Số lần (tùy chọn)
                </label>
                <Input
                  id={`log-reps-${memberId}`}
                  type="number"
                  min={1}
                  max={1000}
                  value={reps}
                  disabled={saving}
                  status={fieldErrors.reps ? 'error' : undefined}
                  onChange={(e) => setReps(e.target.value)}
                />
                {fieldErrors.reps && <div className="trainer-field-error">{fieldErrors.reps}</div>}
              </div>
            </div>

            <div>
              <label
                htmlFor={`log-weight-${memberId}`}
                style={{ display: 'block', marginBottom: 4 }}
              >
                Mức tạ (kg, tùy chọn)
              </label>
              <Input
                id={`log-weight-${memberId}`}
                type="number"
                step="0.5"
                min={0}
                max={9999.99}
                value={weight}
                disabled={saving}
                status={fieldErrors.weight ? 'error' : undefined}
                onChange={(e) => setWeight(e.target.value)}
              />
              {fieldErrors.weight && (
                <div className="trainer-field-error">{fieldErrors.weight}</div>
              )}
            </div>

            <div>
              <Button type="primary" htmlType="submit" loading={saving}>
                Lưu nhật ký
              </Button>
            </div>
          </Space>
        </form>
      </Card>

      <Card size="small" title="Nhật ký đã ghi">
        {logsQuery.loading && <Skeleton active />}
        {Boolean(logsQuery.error) && (
          <Alert
            type="error"
            showIcon
            title={trainerApiDetailMessage(logsQuery.error)}
            action={
              <Button size="small" onClick={logsQuery.reload}>
                Thử lại
              </Button>
            }
          />
        )}
        {!logsQuery.loading && !logsQuery.error && (logsQuery.data?.length ?? 0) === 0 && (
          <Empty description="Chưa có nhật ký tập trong 30 ngày gần đây" />
        )}
        {!logsQuery.loading && !logsQuery.error && (logsQuery.data?.length ?? 0) > 0 && (
          <Space orientation="vertical" size={8} style={{ width: '100%' }}>
            {(logsQuery.data ?? []).map((item) => {
              const volume = formatVolume(item.sets, item.reps)
              return (
                <Card key={item.id} size="small" data-testid="workout-log-item">
                  <Typography.Text strong>{formatVnDate(item.loggedAt)}</Typography.Text> —{' '}
                  <Typography.Text strong>{item.exercise}</Typography.Text>
                  <Typography.Text type="secondary">
                    {volume !== null ? ` · ${volume}` : ''}
                    {item.weight !== null ? ` · ${item.weight} kg` : ''}
                  </Typography.Text>
                </Card>
              )
            })}
          </Space>
        )}
      </Card>
    </Space>
  )
}
