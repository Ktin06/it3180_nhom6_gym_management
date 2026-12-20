import { Alert, Button, Card, Empty, Input, Select, Skeleton, Space, Typography } from 'antd'
import { useEffect, useState, type FormEvent } from 'react'
import { displayClock, INVALID_DATE_TEXT, isIsoDate } from '../../../services/time-text'
import { useRemoteQuery } from '../../../services/use-remote-query'
import {
  memberPtApi,
  type PtAvailability,
  type PtBranchOption,
  type PtTrainerOption,
} from '../api/member-pt-api'
import { trainerApiDetailMessage } from '../api/trainer-api'
import { useMemberPtActions } from '../member-pt-actions'
import { MemberPtNotices } from './MemberPtNotices'
import { DAY_OF_WEEK_LABELS, vnDateIso } from '../trainer-time'

/** Thứ ISO (1 = thứ Hai) của một ngày YYYY-MM-DD. */
const isoWeekday = (date: string) => new Date(`${date}T00:00:00Z`).getUTCDay() || 7

// Giờ rảnh có giây lẻ thì hiện cả giây: hiện 08:00 cho khung 08:00:30 thì người đọc đặt lúc 08:00 rồi bị từ chối.
const range = (slot: PtAvailability) =>
  `${displayClock(slot.startTime)}–${displayClock(slot.endTime)}`

function BookingForm({ trainer }: { trainer: PtTrainerOption }) {
  const slots = useRemoteQuery(memberPtApi.availabilities, trainer.id)
  // Ngày, giờ đang nhập và lượt đặt đang chờ nằm ở sổ thao tác: đổi tab hay rời trang rồi quay lại vẫn còn nguyên.
  const { actions, ledger } = useMemberPtActions()
  const { date, time } = ledger.draft
  const pending = ledger.booking !== undefined
  const [invalid, setInvalid] = useState<string>()
  const results = ledger.notices.length > 0 && <MemberPtNotices />

  function submit(event: FormEvent) {
    event.preventDefault()
    // Nút đang quay không nhận bấm, nhưng Enter trong ô nhập vẫn gửi form: đang chờ thì bỏ qua.
    if (pending) return
    if (!date || !time) {
      // Lượt bấm này thay cho lượt trước: chỉ còn lời nhắc nhập thiếu, không kèm kết quả cũ.
      actions.forgetBookingResult()
      setInvalid('Chọn ngày và giờ bắt đầu.')
      return
    }
    if (!isIsoDate(date)) {
      // Ô ngày của trình duyệt nhận cả năm 5 chữ số; thứ trong tuần và mốc giờ gửi lên không tính được từ ngày đó.
      actions.forgetBookingResult()
      setInvalid(INVALID_DATE_TEXT)
      return
    }
    setInvalid(undefined)
    void actions.book(trainer.fullName)
  }

  function unavailable() {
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
    return <Empty description="Huấn luyện viên chưa khai báo giờ rảnh." />
  }

  // Chưa có form (đang tải, tải lỗi, chưa khai giờ rảnh) thì kết quả của lượt đặt còn chờ vẫn phải hiện.
  if (!slots.data?.length)
    return (
      <Space orientation="vertical" size={12} style={{ width: '100%' }}>
        {unavailable()}
        {results}
      </Space>
    )

  const validDate = isIsoDate(date)
  const daySlots = validDate ? slots.data.filter((slot) => slot.dayOfWeek === isoWeekday(date)) : []

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      <Card size="small" title="Giờ rảnh hằng tuần">
        {slots.data.map((slot) => (
          <div key={slot.id}>
            {DAY_OF_WEEK_LABELS[slot.dayOfWeek]}: {range(slot)}
          </div>
        ))}
      </Card>
      <form className="feature-filters" aria-label="Đặt buổi PT" onSubmit={submit} noValidate>
        <label className="feature-filter">
          Ngày tập
          <Input
            type="date"
            size="large"
            min={vnDateIso()}
            value={date}
            onChange={(e) => actions.editDraft({ date: e.target.value })}
          />
        </label>
        <label className="feature-filter">
          Giờ bắt đầu
          <Input
            type="time"
            size="large"
            value={time}
            onChange={(e) => actions.editDraft({ time: e.target.value })}
          />
        </label>
        <Button type="primary" htmlType="submit" size="large" loading={pending}>
          Đặt buổi
        </Button>
      </form>
      {/* Lời nhắc và kết quả nằm ngay dưới nút vừa bấm, trên dòng gợi ý giờ rảnh. */}
      {invalid && <Alert showIcon type="error" title={invalid} />}
      {results}
      {validDate && (
        <Typography.Text type="secondary">
          {daySlots.length
            ? `Giờ rảnh ngày đã chọn: ${daySlots.map(range).join(', ')}.`
            : 'Huấn luyện viên không có giờ rảnh vào ngày đã chọn.'}
        </Typography.Text>
      )}
    </Space>
  )
}

export function MemberPtBookTab() {
  const [hasChainPt, setHasChainPt] = useState(false)
  const [branches, setBranches] = useState<PtBranchOption[]>([])
  const [selectedBranchId, setSelectedBranchId] = useState<number | undefined>()
  const trainers = useRemoteQuery(memberPtApi.trainers, undefined as number | undefined)
  const { actions, ledger } = useMemberPtActions()

  useEffect(() => {
    let active = true
    memberPtApi
      .myMemberships()
      .then((items) => {
        if (!active) return
        const chainPt = items.some(
          (m) => m.packageType === 'PT' && m.status === 'ACTIVE' && m.branchId === null,
        )
        setHasChainPt(chainPt)
        if (!chainPt) return
        return memberPtApi.branches().then((list) => {
          if (active) setBranches(list)
        })
      })
      .catch(() => {
        if (active) setHasChainPt(false)
      })
    return () => {
      active = false
    }
  }, [])

  function handleBranchChange(branchId: number | undefined) {
    setSelectedBranchId(branchId)
    trainers.changeQuery(branchId)
  }

  // Huấn luyện viên đã chọn từ trước mà không còn trong danh sách thì coi như chưa chọn.
  const selected = trainers.data?.find((trainer) => trainer.id === ledger.draft.trainerId)

  const branchPicker = hasChainPt && branches.length > 0 && (
    <div className="feature-filter">
      <label htmlFor="pt-branch">Chi nhánh</label>
      <Select
        id="pt-branch"
        size="large"
        allowClear
        placeholder="Chi nhánh gốc của tôi"
        value={selectedBranchId}
        onChange={handleBranchChange}
        options={branches.map((branch) => ({
          value: branch.id,
          label: `${branch.name} (${branch.code})`,
        }))}
      />
    </div>
  )

  function content() {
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
            value={selected?.id}
            onChange={actions.selectTrainer}
            options={trainers.data.map((trainer) => ({
              value: trainer.id,
              label: trainer.specialties
                ? `${trainer.fullName} · ${trainer.specialties}`
                : trainer.fullName,
            }))}
          />
        </div>
        {selected && <BookingForm key={selected.id} trainer={selected} />}
      </Space>
    )
  }

  return (
    <Space orientation="vertical" size={12} style={{ width: '100%' }}>
      {branchPicker}
      {content()}
      {/* Chưa mở form của huấn luyện viên nào (kể cả khi danh sách tải lỗi) thì kết quả hiện ở đây. */}
      {!selected && ledger.notices.length > 0 && <MemberPtNotices />}
    </Space>
  )
}
