import { CalendarOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import {
  Alert,
  Button,
  Card,
  Empty,
  Input,
  Popconfirm,
  Select,
  Skeleton,
  Space,
  Typography,
} from 'antd'
import { type FormEvent, useCallback, useMemo, useRef, useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { trainerApi, trainerApiDetailMessage, trainerApiFieldErrors } from '../api/trainer-api'
import { DAY_OF_WEEK_LABELS, DAY_OF_WEEK_OPTIONS, formatClockTime } from '../trainer-time'
import type {
  TrainerAvailability,
  TrainerAvailabilityGateway,
  TrainerAvailabilityInput,
} from '../types/trainer'
import '../../../components/feature-pages.css'
import '../trainer.css'

export interface TrainerAvailabilityPageProps {
  api?: TrainerAvailabilityGateway
}

interface SlotForm {
  dayOfWeek?: number
  startTime: string
  endTime: string
}

const EMPTY_FORM: SlotForm = { dayOfWeek: undefined, startTime: '', endTime: '' }

function validate(form: SlotForm): Record<string, string> {
  const errors: Record<string, string> = {}
  if (form.dayOfWeek === undefined) errors.dayOfWeek = 'Vui lòng chọn thứ trong tuần.'
  if (!form.startTime) errors.startTime = 'Vui lòng nhập giờ bắt đầu.'
  if (!form.endTime) errors.endTime = 'Vui lòng nhập giờ kết thúc.'
  if (form.startTime && form.endTime && form.endTime <= form.startTime) {
    errors.endTime = 'Giờ kết thúc phải sau giờ bắt đầu.'
  }
  return errors
}

function sortSlots(slots: TrainerAvailability[]): TrainerAvailability[] {
  return [...slots].sort(
    (a, b) => a.dayOfWeek - b.dayOfWeek || a.startTime.localeCompare(b.startTime) || a.id - b.id,
  )
}

/** Trang Lịch rảnh (M-01): huấn luyện viên xem, thêm, sửa, xóa khung rảnh hằng tuần (UC-F9.1). */
export function TrainerAvailabilityPage({ api = trainerApi }: TrainerAvailabilityPageProps) {
  const loadSchedule = useCallback(() => api.getSchedule(), [api])
  const scheduleQuery = useRemoteQuery(loadSchedule, undefined)
  const slots = useMemo(
    () => sortSlots(scheduleQuery.data?.availabilities ?? []),
    [scheduleQuery.data],
  )

  const [form, setForm] = useState<SlotForm>(EMPTY_FORM)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [saving, setSaving] = useState(false)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string>()
  const [listError, setListError] = useState<string>()
  const [successText, setSuccessText] = useState<string>()
  const [deletingId, setDeletingId] = useState<number | null>(null)
  // Lưu và xóa không chạy chồng nhau: ref chặn cả lần bấm liền trước khi giao diện kịp khóa nút.
  const mutating = useRef(false)
  const busy = saving || deletingId !== null

  function resetForm() {
    setForm(EMPTY_FORM)
    setEditingId(null)
    setFieldErrors({})
    setFormError(undefined)
  }

  function startEdit(slot: TrainerAvailability) {
    setEditingId(slot.id)
    setForm({
      dayOfWeek: slot.dayOfWeek,
      startTime: formatClockTime(slot.startTime),
      endTime: formatClockTime(slot.endTime),
    })
    setFieldErrors({})
    setFormError(undefined)
    setSuccessText(undefined)
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setFormError(undefined)
    setSuccessText(undefined)
    setListError(undefined)
    const errors = validate(form)
    setFieldErrors(errors)
    if (Object.keys(errors).length > 0 || mutating.current) return

    const payload: TrainerAvailabilityInput = {
      dayOfWeek: form.dayOfWeek as number,
      startTime: form.startTime,
      endTime: form.endTime,
    }
    mutating.current = true
    setSaving(true)
    try {
      if (editingId === null) {
        await api.createAvailability(payload)
        setSuccessText('Đã thêm khung giờ rảnh.')
      } else {
        await api.updateAvailability(editingId, payload)
        setSuccessText('Đã cập nhật khung giờ rảnh.')
      }
      resetForm()
      scheduleQuery.reload()
    } catch (cause) {
      const apiFieldErrors = trainerApiFieldErrors(cause)
      if (Object.keys(apiFieldErrors).length > 0) {
        setFieldErrors(apiFieldErrors)
      } else {
        setFormError(trainerApiDetailMessage(cause))
      }
    } finally {
      mutating.current = false
      setSaving(false)
    }
  }

  async function handleDelete(slot: TrainerAvailability) {
    if (mutating.current) return
    mutating.current = true
    setDeletingId(slot.id)
    setListError(undefined)
    setSuccessText(undefined)
    try {
      await api.deleteAvailability(slot.id)
      if (editingId === slot.id) resetForm()
      setSuccessText('Đã xóa khung giờ rảnh.')
      scheduleQuery.reload()
    } catch (cause) {
      setListError(trainerApiDetailMessage(cause))
    } finally {
      mutating.current = false
      setDeletingId(null)
    }
  }

  const slotsByDay = DAY_OF_WEEK_OPTIONS.map((day) => ({
    ...day,
    slots: slots.filter((slot) => slot.dayOfWeek === day.value),
  })).filter((day) => day.slots.length > 0)

  return (
    <section className="feature-page" aria-labelledby="trainer-availability-heading">
      <div className="trainer-page-header">
        <div>
          <Typography.Title level={2} id="trainer-availability-heading" style={{ marginBottom: 4 }}>
            <CalendarOutlined /> Lịch rảnh
          </Typography.Title>
          <Typography.Text type="secondary">
            Khung giờ rảnh lặp lại hằng tuần. Hội viên chỉ đặt được buổi PT trong các khung này.
          </Typography.Text>
        </div>
        <Button icon={<ReloadOutlined />} onClick={scheduleQuery.reload}>
          Tải lại
        </Button>
      </div>

      <Space orientation="vertical" size={16} style={{ width: '100%' }}>
        {successText && (
          <Alert
            type="success"
            showIcon
            closable
            onClose={() => setSuccessText(undefined)}
            title={successText}
          />
        )}

        <Card size="small" title={editingId === null ? 'Thêm khung rảnh' : 'Sửa khung rảnh'}>
          <form onSubmit={(e) => void handleSubmit(e)} noValidate aria-label="Khung giờ rảnh">
            <Space orientation="vertical" size={12} style={{ width: '100%' }}>
              {formError && <Alert type="error" showIcon title={formError} />}
              <div className="trainer-slot-form">
                <div>
                  <label htmlFor="slot-day" className="trainer-field-label">
                    Thứ
                  </label>
                  <Select
                    id="slot-day"
                    style={{ width: '100%' }}
                    placeholder="Chọn thứ"
                    value={form.dayOfWeek}
                    options={DAY_OF_WEEK_OPTIONS}
                    disabled={busy}
                    status={fieldErrors.dayOfWeek ? 'error' : undefined}
                    onChange={(value: number) => setForm((prev) => ({ ...prev, dayOfWeek: value }))}
                  />
                  {fieldErrors.dayOfWeek && (
                    <div className="trainer-field-error">{fieldErrors.dayOfWeek}</div>
                  )}
                </div>
                <div>
                  <label htmlFor="slot-start" className="trainer-field-label">
                    Giờ bắt đầu
                  </label>
                  <Input
                    id="slot-start"
                    type="time"
                    value={form.startTime}
                    disabled={busy}
                    status={fieldErrors.startTime ? 'error' : undefined}
                    onChange={(e) => setForm((prev) => ({ ...prev, startTime: e.target.value }))}
                  />
                  {fieldErrors.startTime && (
                    <div className="trainer-field-error">{fieldErrors.startTime}</div>
                  )}
                </div>
                <div>
                  <label htmlFor="slot-end" className="trainer-field-label">
                    Giờ kết thúc
                  </label>
                  <Input
                    id="slot-end"
                    type="time"
                    value={form.endTime}
                    disabled={busy}
                    status={fieldErrors.endTime ? 'error' : undefined}
                    onChange={(e) => setForm((prev) => ({ ...prev, endTime: e.target.value }))}
                  />
                  {fieldErrors.endTime && (
                    <div className="trainer-field-error">{fieldErrors.endTime}</div>
                  )}
                </div>
              </div>
              <div className="trainer-form-actions">
                {editingId !== null && (
                  <Button onClick={resetForm} disabled={busy}>
                    Hủy sửa
                  </Button>
                )}
                <Button
                  type="primary"
                  htmlType="submit"
                  loading={saving}
                  disabled={deletingId !== null}
                  icon={editingId === null ? <PlusOutlined /> : undefined}
                >
                  {editingId === null ? 'Thêm khung rảnh' : 'Lưu thay đổi'}
                </Button>
              </div>
            </Space>
          </form>
        </Card>

        {listError && (
          <Alert
            type="error"
            showIcon
            closable
            onClose={() => setListError(undefined)}
            title={listError}
          />
        )}

        {scheduleQuery.loading && (
          <Card>
            <Skeleton active />
          </Card>
        )}

        {Boolean(scheduleQuery.error) && (
          <Alert
            type="error"
            showIcon
            title={trainerApiDetailMessage(scheduleQuery.error)}
            action={
              <Button size="small" onClick={scheduleQuery.reload}>
                Thử lại
              </Button>
            }
          />
        )}

        {!scheduleQuery.loading && !scheduleQuery.error && slots.length === 0 && (
          <Card>
            <Empty description="Chưa khai báo khung giờ rảnh nào" />
          </Card>
        )}

        {!scheduleQuery.loading && !scheduleQuery.error && slots.length > 0 && (
          <div className="trainer-day-grid">
            {slotsByDay.map((day) => (
              <Card key={day.value} size="small" title={DAY_OF_WEEK_LABELS[day.value]}>
                <ul className="trainer-slot-list" aria-label={`Khung rảnh ${day.label}`}>
                  {day.slots.map((slot) => {
                    const range = `${formatClockTime(slot.startTime)}–${formatClockTime(slot.endTime)}`
                    return (
                      <li key={slot.id} className="trainer-slot-item">
                        <Typography.Text strong>{range}</Typography.Text>
                        <Space size={4} wrap>
                          <Button
                            size="small"
                            aria-label={`Sửa khung ${day.label} ${range}`}
                            // Lưu hoặc xóa xong sẽ đặt lại form: không cho mở sửa khung khác trong lúc chờ.
                            disabled={busy}
                            onClick={() => startEdit(slot)}
                          >
                            Sửa
                          </Button>
                          <Popconfirm
                            title="Xóa khung giờ rảnh này?"
                            okText="Đồng ý xóa"
                            cancelText="Không"
                            onConfirm={() => handleDelete(slot)}
                            disabled={busy}
                          >
                            <Button
                              size="small"
                              danger
                              loading={deletingId === slot.id}
                              disabled={busy && deletingId !== slot.id}
                              aria-label={`Xóa khung ${day.label} ${range}`}
                            >
                              Xóa
                            </Button>
                          </Popconfirm>
                        </Space>
                      </li>
                    )
                  })}
                </ul>
              </Card>
            ))}
          </div>
        )}
      </Space>
    </section>
  )
}
