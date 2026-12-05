import { Alert, Button, Card, Empty, Input, Select, Skeleton, Space, Typography } from 'antd'
import { useRef, useState, type FormEvent } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { memberPtApi, type PtAvailability } from '../api/member-pt-api'
import { trainerApiDetailMessage } from '../api/trainer-api'
import { DAY_OF_WEEK_LABELS, formatClockTime, vnDateIso } from '../trainer-time'

/** Thứ ISO (1 = thứ Hai) của một ngày YYYY-MM-DD. */
const isoWeekday = (date: string) => new Date(`${date}T00:00:00Z`).getUTCDay() || 7

const range = (slot: PtAvailability) =>
  `${formatClockTime(slot.startTime)}–${formatClockTime(slot.endTime)}`

function BookingForm({ trainerId, onBooked }: { trainerId: number; onBooked: () => void }) {
  const slots = useRemoteQuery(memberPtApi.availabilities, trainerId)
  const [date, setDate] = useState('')
  const [time, setTime] = useState('')
  const [pending, setPending] = useState(false)
  const running = useRef(false)
  // Người dùng sửa ngày hoặc giờ trong lúc chờ thì đặt xong không xóa giá trị đang nhập.
  const editedWhilePending = useRef(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string }>()
  const daySlots = date ? slots.data?.filter((slot) => slot.dayOfWeek === isoWeekday(date)) : []

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!date || !time) {
      setFeedback({ type: 'error', text: 'Chọn ngày và giờ bắt đầu.' })
      return
    }
    if (running.current) return
    running.current = true
    editedWhilePending.current = false
    setPending(true)
    setFeedback(undefined)
    try {
      // Giờ nhập là giờ Việt Nam (UTC+7, không đổi mùa).
      await memberPtApi.book(trainerId, `${date}T${time}:00+07:00`)
      setFeedback({ type: 'success', text: 'Đã đặt buổi PT 60 phút.' })
      if (!editedWhilePending.current) setTime('')
      onBooked()
    } catch (error) {
      setFeedback({ type: 'error', text: trainerApiDetailMessage(error) })
    } finally {
      running.current = false
      setPending(false)
    }
  }

  if (slots.loading) return <Skeleton active />
  if (slots.error)
    return (
      <Alert
        type="error"
        showIcon
        title={trainerApiDetailMessage(slots.error)}
        action={<Button onClick={slots.reload}>Thử lại</Button>}
      />
    )
  if (!slots.data?.length) return <Empty description="Huấn luyện viên chưa khai báo giờ rảnh." />

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      <Card size="small" title="Giờ rảnh hằng tuần">
        {slots.data.map((slot) => (
          <div key={slot.id}>
            {DAY_OF_WEEK_LABELS[slot.dayOfWeek]}: {range(slot)}
          </div>
        ))}
      </Card>
      <form
        className="feature-filters"
        aria-label="Đặt buổi PT"
        onSubmit={(event) => void submit(event)}
        noValidate
      >
        <label className="feature-filter">
          Ngày tập
          <Input
            type="date"
            size="large"
            min={vnDateIso()}
            value={date}
            onChange={(e) => {
              editedWhilePending.current = true
              setDate(e.target.value)
            }}
          />
        </label>
        <label className="feature-filter">
          Giờ bắt đầu
          <Input
            type="time"
            size="large"
            value={time}
            onChange={(e) => {
              editedWhilePending.current = true
              setTime(e.target.value)
            }}
          />
        </label>
        <Button type="primary" htmlType="submit" size="large" loading={pending}>
          Đặt buổi
        </Button>
      </form>
      {date && (
        <Typography.Text type="secondary">
          {daySlots?.length
            ? `Giờ rảnh ngày đã chọn: ${daySlots.map(range).join(', ')}.`
            : 'Huấn luyện viên không có giờ rảnh vào ngày đã chọn.'}
        </Typography.Text>
      )}
      {feedback && <Alert showIcon type={feedback.type} title={feedback.text} />}
    </Space>
  )
}

export function MemberPtBookTab({ onBooked }: { onBooked: () => void }) {
  const trainers = useRemoteQuery(memberPtApi.trainers, undefined)
  const [trainerId, setTrainerId] = useState<number>()

  if (trainers.loading) return <Skeleton active />
  if (trainers.error)
    return (
      <Alert
        type="error"
        showIcon
        title={trainerApiDetailMessage(trainers.error)}
        action={<Button onClick={trainers.reload}>Thử lại</Button>}
      />
    )
  if (!trainers.data?.length) return <Empty description="Chi nhánh chưa có huấn luyện viên." />

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      <div className="feature-filter">
        <label htmlFor="pt-trainer">Huấn luyện viên</label>
        <Select
          id="pt-trainer"
          size="large"
          placeholder="Chọn huấn luyện viên"
          value={trainerId}
          onChange={setTrainerId}
          options={trainers.data.map((trainer) => ({
            value: trainer.id,
            label: trainer.specialties
              ? `${trainer.fullName} · ${trainer.specialties}`
              : trainer.fullName,
          }))}
        />
      </div>
      {trainerId !== undefined && (
        <BookingForm key={trainerId} trainerId={trainerId} onBooked={onBooked} />
      )}
    </Space>
  )
}
