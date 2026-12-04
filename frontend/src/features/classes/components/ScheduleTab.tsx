import { Alert, Button, Card, Pagination, Popconfirm, Tag, Typography } from 'antd'
import { useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { formatVnDate } from '../../trainer/trainer-time'
import { ClassQueryState } from '../ClassCalendar'
import { managerClassApi, type ClassSchedule, type ScheduleInput } from '../manager-class-api'
import { useClassAction } from '../use-class-action'
import { dayOptions } from '../schedule-days'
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
  const list = useRemoteQuery(managerClassApi.schedules, 0 as number)
  const options = useRemoteQuery(loadOptions, undefined)
  const action = useClassAction(list.reload)
  // null: đóng form; 'new': tạo mới; còn lại: lịch đang sửa.
  const [editing, setEditing] = useState<ClassSchedule | 'new' | null>(null)

  async function save(input: ScheduleInput) {
    const target = editing
    const saved = await action.run(
      () =>
        target && target !== 'new'
          ? managerClassApi.updateSchedule(target.id, input)
          : managerClassApi.createSchedule(input),
      target === 'new' ? 'Đã tạo lịch lặp.' : 'Đã lưu lịch lặp. Buổi đã sinh giữ nguyên.',
    )
    // Chỉ đóng form vừa lưu; lịch khác mở sửa trong lúc chờ vẫn giữ nguyên.
    if (saved) setEditing((open) => (open === target ? null : open))
  }

  const names = options.data
  const typeName = (id: number) =>
    names?.classTypes.find((type) => type.id === id)?.name ?? `Loại lớp #${id}`
  const roomName = (id: number) =>
    names?.rooms.find((room) => room.id === id)?.name ?? `Phòng #${id}`
  const trainerName = (id: number) =>
    names?.trainers.find((trainer) => trainer.id === id)?.fullName ?? `Huấn luyện viên #${id}`

  return (
    <div className="class-calendar-page">
      {action.feedback && (
        <Alert showIcon type={action.feedback.type} title={action.feedback.text} />
      )}
      {Boolean(options.error) && (
        <Alert
          type="warning"
          title="Chưa tải được danh sách loại lớp, phòng, huấn luyện viên."
          action={<Button onClick={options.reload}>Thử lại</Button>}
        />
      )}
      {editing === null ? (
        <div>
          <Button
            type="primary"
            size="large"
            disabled={!options.data}
            onClick={() => setEditing('new')}
          >
            Tạo lịch lặp
          </Button>
        </div>
      ) : (
        options.data && (
          <Card title={editing === 'new' ? 'Tạo lịch lặp' : 'Sửa lịch lặp'}>
            <ScheduleForm
              key={editing === 'new' ? 'new' : editing.id}
              schedule={editing === 'new' ? undefined : editing}
              options={options.data}
              pending={action.pending}
              onSubmit={(input) => void save(input)}
              onCancel={() => setEditing(null)}
            />
          </Card>
        )
      )}
      <ClassQueryState
        {...list}
        empty={!list.data?.content.length}
        emptyLabel="Chi nhánh chưa có lịch lặp."
      />
      <div className="class-calendar-grid">
        {list.data?.content.map((schedule) => {
          const day = dayOptions.find((option) => option.value === schedule.dayOfWeek)?.label
          const name = `${typeName(schedule.classTypeId)} · ${day}`
          return (
            <Card key={schedule.id} size="small" role="article" aria-label={name}>
              <Typography.Title level={5}>{name}</Typography.Title>
              {schedule.status === 'INACTIVE' && <Tag>Đã ngừng</Tag>}
              <div>
                {schedule.startTime.slice(0, 5)}–{schedule.endTime.slice(0, 5)} ·{' '}
                {roomName(schedule.roomId)} · {schedule.capacity} chỗ
              </div>
              <div>{trainerName(schedule.trainerId)}</div>
              <Typography.Text type="secondary">
                Từ {formatVnDate(schedule.validFrom)}
                {schedule.validTo ? ` đến ${formatVnDate(schedule.validTo)}` : ''}
              </Typography.Text>
              {schedule.status === 'ACTIVE' && (
                <div className="class-calendar-actions">
                  <Button disabled={!options.data} onClick={() => setEditing(schedule)}>
                    Sửa
                  </Button>
                  <Popconfirm
                    title="Ngừng lịch lặp này?"
                    description="Các buổi đã sinh vẫn giữ nguyên."
                    okText="Ngừng lịch"
                    cancelText="Không"
                    onConfirm={() =>
                      action.run(
                        () => managerClassApi.deactivateSchedule(schedule.id),
                        'Đã ngừng lịch lặp.',
                      )
                    }
                  >
                    <Button danger disabled={action.pending}>
                      Ngừng lịch
                    </Button>
                  </Popconfirm>
                </div>
              )}
            </Card>
          )
        })}
      </div>
      {list.data && list.data.totalPages > 1 && (
        <Pagination
          current={list.query + 1}
          pageSize={list.data.size}
          total={list.data.totalElements}
          showSizeChanger={false}
          onChange={(page) => list.changeQuery(page - 1)}
        />
      )}
    </div>
  )
}
