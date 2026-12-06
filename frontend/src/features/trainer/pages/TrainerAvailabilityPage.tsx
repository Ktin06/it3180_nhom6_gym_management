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
import { type FormEvent, useMemo, useState, useSyncExternalStore } from 'react'
import { trainerApi, trainerApiDetailMessage } from '../api/trainer-api'
import {
  availabilityActionsFor,
  availabilityBusy,
  type AvailabilityDraft,
  type TrainerDataTopic,
} from '../trainer-actions'
import { DAY_OF_WEEK_LABELS, DAY_OF_WEEK_OPTIONS, formatClockTime } from '../trainer-time'
import type { TrainerAvailability, TrainerAvailabilityGateway } from '../types/trainer'
import { useTrainerSchedule } from '../use-trainer-schedule'
import '../../../components/feature-pages.css'
import '../trainer.css'

export interface TrainerAvailabilityPageProps {
  api?: TrainerAvailabilityGateway
}

const EMPTY_DRAFT: AvailabilityDraft = {
  editing: null,
  dayOfWeek: undefined,
  startTime: '',
  endTime: '',
}

const RELOAD_ON: readonly TrainerDataTopic[] = ['availabilities']

/**
 * Giờ gửi lên API. Ô nhập chỉ hiện giờ và phút: ô nào người dùng không đổi thì gửi lại đúng chuỗi API đã trả,
 * để phần giây của giờ đó không bị mất.
 */
function submittedTime(entered: string, original: string | undefined): string {
  return original !== undefined && entered === formatClockTime(original) ? original : entered
}

/** Thêm phần giây còn thiếu để "HH:mm" và "HH:mm:ss" so sánh được với nhau. */
function withSeconds(time: string): string {
  return /^\d{2}:\d{2}$/.test(time) ? `${time}:00` : time
}

function validate(
  dayOfWeek: number | undefined,
  startTime: string,
  endTime: string,
): Record<string, string> {
  const errors: Record<string, string> = {}
  if (dayOfWeek === undefined) errors.dayOfWeek = 'Vui lòng chọn thứ trong tuần.'
  if (!startTime) errors.startTime = 'Vui lòng nhập giờ bắt đầu.'
  if (!endTime) errors.endTime = 'Vui lòng nhập giờ kết thúc.'
  if (startTime && endTime && withSeconds(endTime) <= withSeconds(startTime)) {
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
  // Khóa và kết quả lưu, xóa nằm ngoài component: rời màn rồi quay lại khi yêu cầu còn chờ thì vẫn còn nguyên.
  const actions = useMemo(() => availabilityActionsFor(api), [api])
  const ledger = useSyncExternalStore(actions.subscribe, actions.getSnapshot)
  const scheduleQuery = useTrainerSchedule(api, undefined, actions, RELOAD_ON)
  // Danh sách tải trước một thao tác vừa xong là danh sách cũ: chờ danh sách mới, không cho thao tác trên dòng cũ.
  const loaded = scheduleQuery.current
  const schedule = loaded && loaded.revision >= ledger.revision ? loaded.schedule : undefined
  const loading = scheduleQuery.loading || (loaded !== undefined && !schedule)
  const slots = useMemo(() => sortSlots(schedule?.availabilities ?? []), [schedule])

  // Bản nháp chưa gửi là của riêng màn đang mở. Bản đã gửi (đang chờ lưu, hoặc vừa bị từ chối) nằm ở sổ thao tác
  // và thay cho bản nháp đó: rời màn rồi quay lại vẫn thấy đúng form đã gửi cùng kết quả của nó.
  const [ownDraft, setOwnDraft] = useState<AvailabilityDraft>(EMPTY_DRAFT)
  const [inputErrors, setInputErrors] = useState<Record<string, string>>({})
  const submitted = ledger.submitted
  const draft = submitted?.draft ?? ownDraft
  const editing = draft.editing
  const formError = submitted?.formError
  const fieldErrors = { ...submitted?.fieldErrors, ...inputErrors }
  const { success: successText, listError } = ledger
  // Lưu và xóa không chạy chồng nhau: trong lúc một yêu cầu còn chờ thì cả form lẫn danh sách đều khóa.
  const saving = submitted?.pending === true
  const deletingId = ledger.deletingId ?? null
  const busy = availabilityBusy(ledger)

  function changeDraft(change: Partial<AvailabilityDraft>) {
    const next = { ...draft, ...change }
    if (submitted) actions.reviseSubmitted(next)
    else setOwnDraft(next)
  }

  function resetForm() {
    actions.discardSubmitted()
    setOwnDraft(EMPTY_DRAFT)
    setInputErrors({})
  }

  function startEdit(slot: TrainerAvailability) {
    actions.discardSubmitted()
    actions.dismiss('success')
    setOwnDraft({
      editing: slot,
      dayOfWeek: slot.dayOfWeek,
      startTime: formatClockTime(slot.startTime),
      endTime: formatClockTime(slot.endTime),
    })
    setInputErrors({})
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    // Xét theo sổ thao tác ngay lúc bấm, không theo lần render gần nhất: hai lần gửi liền nhau chỉ một lần đi.
    if (availabilityBusy(actions.getSnapshot())) return
    actions.dismiss('success', 'listError')
    const startTime = submittedTime(draft.startTime, editing?.startTime)
    const endTime = submittedTime(draft.endTime, editing?.endTime)
    const errors = validate(draft.dayOfWeek, startTime, endTime)
    setInputErrors(errors)
    if (Object.keys(errors).length > 0) {
      // Bản này không gửi đi. Nếu nó là bản vừa bị API từ chối thì trở lại làm bản nháp của màn, bỏ lỗi cũ của API.
      actions.discardSubmitted()
      setOwnDraft(draft)
      return
    }
    // Từ đây sổ thao tác giữ bản nháp: lưu xong thì form trống, bị từ chối thì form còn nguyên kèm lỗi.
    setOwnDraft(EMPTY_DRAFT)
    void actions.save(draft, { dayOfWeek: draft.dayOfWeek as number, startTime, endTime })
  }

  async function handleDelete(slot: TrainerAvailability) {
    const removed = await actions.remove(slot)
    // Form khóa suốt lúc chờ xóa nên bản nháp lúc này vẫn là bản lúc bấm xóa: đang sửa khung vừa xóa thì bỏ form.
    if (removed && ownDraft.editing?.id === slot.id) {
      setOwnDraft(EMPTY_DRAFT)
      setInputErrors({})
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
            onClose={() => actions.dismiss('success')}
            title={successText}
          />
        )}

        <Card size="small" title={editing === null ? 'Thêm khung rảnh' : 'Sửa khung rảnh'}>
          <form onSubmit={handleSubmit} noValidate aria-label="Khung giờ rảnh">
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
                    value={draft.dayOfWeek}
                    options={DAY_OF_WEEK_OPTIONS}
                    disabled={busy}
                    status={fieldErrors.dayOfWeek ? 'error' : undefined}
                    onChange={(value: number) => changeDraft({ dayOfWeek: value })}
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
                    value={draft.startTime}
                    disabled={busy}
                    status={fieldErrors.startTime ? 'error' : undefined}
                    onChange={(e) => changeDraft({ startTime: e.target.value })}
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
                    value={draft.endTime}
                    disabled={busy}
                    status={fieldErrors.endTime ? 'error' : undefined}
                    onChange={(e) => changeDraft({ endTime: e.target.value })}
                  />
                  {fieldErrors.endTime && (
                    <div className="trainer-field-error">{fieldErrors.endTime}</div>
                  )}
                </div>
              </div>
              <div className="trainer-form-actions">
                {editing !== null && (
                  <Button onClick={resetForm} disabled={busy}>
                    Hủy sửa
                  </Button>
                )}
                <Button
                  type="primary"
                  htmlType="submit"
                  loading={saving}
                  disabled={deletingId !== null}
                  icon={editing === null ? <PlusOutlined /> : undefined}
                >
                  {editing === null ? 'Thêm khung rảnh' : 'Lưu thay đổi'}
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
            onClose={() => actions.dismiss('listError')}
            title={listError}
          />
        )}

        {loading && (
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

        {schedule && slots.length === 0 && (
          <Card>
            <Empty description="Chưa khai báo khung giờ rảnh nào" />
          </Card>
        )}

        {schedule && slots.length > 0 && (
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
                            // Hộp thoại mở sẵn từ trước khi một yêu cầu khác bắt đầu thì chờ yêu cầu đó xong mới xóa được.
                            okButtonProps={{ disabled: busy && deletingId !== slot.id }}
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
