import { Alert, Button, Card, Pagination, Popconfirm, Tag, Typography } from 'antd'
import { useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { formatVnDate } from '../../trainer/trainer-time'
import { ClassQueryState } from '../ClassCalendar'
import {
  besideTrigger,
  rowState,
  useClassActions,
  useStampedList,
  type RowKey,
} from '../class-actions'
import { managerClassApi, type ClassSchedule, type ScheduleInput } from '../manager-class-api'
import { dayOptions } from '../schedule-days'
import { ClassNotices } from './ClassNotices'
import { ScheduleForm, type ScheduleOptions } from './ScheduleForm'

async function loadOptions(): Promise<ScheduleOptions> {
  const [classTypes, rooms, trainers] = await Promise.all([
    managerClassApi.classTypes(),
    managerClassApi.rooms(),
    managerClassApi.trainers(),
  ])
  return { classTypes, rooms, trainers }
}

export function ScheduleTab() {
  const { actions, ledger, busy } = useClassActions('schedules')
  const list = useStampedList(managerClassApi.schedules, 0 as number, ledger.revision)
  const options = useRemoteQuery(loadOptions, undefined)
  // null: đóng form; 'new': tạo mới; còn lại: lịch đang sửa.
  const [editing, setEditing] = useState<ClassSchedule | 'new' | null>(null)
  const page = list.shown?.data
  // Chưa có danh sách nào thì không có gì để coi là cũ.
  const state = (row: RowKey) => rowState(ledger, row, list.shown?.revision ?? ledger.revision)
  const creating = state('new')
  // Lịch đã ngừng (vừa ngừng xong, hoặc danh sách mới cho thấy đã ngừng) thì form sửa của nó đóng.
  const stopped = (id: number) =>
    state(id).becomes === 'INACTIVE' ||
    page?.content.find((schedule) => schedule.id === id)?.status === 'INACTIVE'
  const open = editing !== null && editing !== 'new' && stopped(editing.id) ? null : editing

  async function save(input: ScheduleInput) {
    const target = open
    if (target === null) return
    const saved = await actions.run({
      row: target === 'new' ? 'new' : target.id,
      what: 'save',
      action: () =>
        target === 'new'
          ? managerClassApi.createSchedule(input)
          : managerClassApi.updateSchedule(target.id, input),
      success: target === 'new' ? 'Đã tạo lịch lặp.' : 'Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.',
    })
    // Chỉ đóng form vừa lưu; lịch khác mở sửa trong lúc chờ vẫn giữ nguyên.
    if (saved) setEditing((shown) => (shown === target ? null : shown))
  }

  const names = options.data
  const typeName = (id: number) =>
    names?.classTypes.find((type) => type.id === id)?.name ?? `Loại lớp #${id}`
  const roomName = (id: number) =>
    names?.rooms.find((room) => room.id === id)?.name ?? `Phòng #${id}`
  const trainerName = (id: number) =>
    names?.trainers.find((trainer) => trainer.id === id)?.fullName ?? `Huấn luyện viên #${id}`
  const formRow = open === null ? undefined : state(open === 'new' ? 'new' : open.id)

  return (
    <div className="class-calendar-page">
      <ClassNotices actions={actions} ledger={ledger} />
      {Boolean(options.error) && (
        <Alert
          type="warning"
          title="Chưa tải được danh sách loại lớp, phòng, huấn luyện viên."
          action={<Button onClick={options.reload}>Thử lại</Button>}
        />
      )}
      {open === null || !formRow ? (
        <div>
          <Button
            type="primary"
            size="large"
            loading={creating.sending !== undefined}
            disabled={!options.data || (creating.locked && creating.sending === undefined)}
            onClick={() => setEditing('new')}
          >
            Tạo lịch lặp
          </Button>
        </div>
      ) : (
        options.data && (
          <Card title={open === 'new' ? 'Tạo lịch lặp' : 'Sửa lịch lặp'}>
            <ScheduleForm
              key={open === 'new' ? 'new' : open.id}
              schedule={open === 'new' ? undefined : open}
              options={options.data}
              saving={formRow.sending === 'save'}
              blocked={busy || formRow.locked}
              onSubmit={(input) => void save(input)}
              onCancel={() => setEditing(null)}
            />
          </Card>
        )
      )}
      <ClassQueryState
        {...list}
        empty={!page?.content.length}
        emptyLabel="Chi nhánh chưa có lịch lặp."
      />
      <div className="class-calendar-grid">
        {page?.content.map((schedule) => {
          const day = dayOptions.find((option) => option.value === schedule.dayOfWeek)?.label
          const name = `${typeName(schedule.classTypeId)} · ${day}`
          const { sending, becomes, locked } = state(schedule.id)
          // Lịch vừa ngừng xong hiện ngay Đã ngừng, không chờ danh sách mới.
          const status = becomes === 'INACTIVE' ? 'INACTIVE' : schedule.status
          return (
            <Card key={schedule.id} size="small" role="article" aria-label={name}>
              <Typography.Title level={5}>{name}</Typography.Title>
              {status === 'INACTIVE' && <Tag>Đã ngừng</Tag>}
              <div>
                {schedule.startTime.slice(0, 5)}–{schedule.endTime.slice(0, 5)} ·{' '}
                {roomName(schedule.roomId)} · {schedule.capacity} chỗ
              </div>
              <div>{trainerName(schedule.trainerId)}</div>
              <Typography.Text type="secondary">
                Từ {formatVnDate(schedule.validFrom)}
                {schedule.validTo ? ` đến ${formatVnDate(schedule.validTo)}` : ''}
              </Typography.Text>
              {status === 'ACTIVE' && (
                <div className="class-calendar-actions">
                  <Button
                    loading={sending === 'save'}
                    disabled={!options.data || (locked && sending !== 'save')}
                    onClick={() => setEditing(schedule)}
                  >
                    Sửa
                  </Button>
                  <Popconfirm
                    title="Ngừng lịch lặp này?"
                    description="Các buổi đã sinh vẫn giữ nguyên."
                    okText="Ngừng lịch"
                    cancelText="Không"
                    getPopupContainer={besideTrigger}
                    disabled={busy || locked}
                    onConfirm={() => {
                      // Không trả promise: hộp thoại đóng ngay, nút Ngừng lịch quay cho tới khi có kết quả.
                      void actions.run({
                        row: schedule.id,
                        what: 'deactivate',
                        action: () => managerClassApi.deactivateSchedule(schedule.id),
                        success: 'Đã ngừng lịch lặp.',
                        becomes: 'INACTIVE',
                      })
                    }}
                  >
                    <Button
                      danger
                      loading={sending === 'deactivate'}
                      disabled={(busy || locked) && sending !== 'deactivate'}
                    >
                      Ngừng lịch
                    </Button>
                  </Popconfirm>
                </div>
              )}
            </Card>
          )
        })}
      </div>
      {page && page.totalPages > 1 && (
        <Pagination
          current={list.query + 1}
          pageSize={page.size}
          total={page.totalElements}
          showSizeChanger={false}
          onChange={(next) => list.changeQuery(next - 1)}
        />
      )}
    </div>
  )
}
