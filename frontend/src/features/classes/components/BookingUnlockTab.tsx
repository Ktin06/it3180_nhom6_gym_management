import { Alert, Button, Card, Input, Popconfirm, Typography } from 'antd'
import { membersApi } from '../../members/api/members'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../ClassCalendar'
import { managerClassApi } from '../manager-class-api'
import { useClassAction } from '../use-class-action'

async function findMembers(keyword: string) {
  if (!keyword) return []
  return (await membersApi.list({ keyword, page: 0, size: 10 })).content
}

export function BookingUnlockTab() {
  const members = useRemoteQuery(findMembers, '' as string)
  const action = useClassAction()

  return (
    <div className="class-calendar-page">
      <Input.Search
        size="large"
        aria-label="Tìm hội viên"
        placeholder="Tên, mã hội viên hoặc số điện thoại"
        enterButton="Tìm"
        onSearch={(value) => members.changeQuery(value.trim())}
      />
      {action.feedback && (
        <Alert showIcon type={action.feedback.type} title={action.feedback.text} />
      )}
      {members.query ? (
        <ClassQueryState
          {...members}
          empty={!members.data?.length}
          emptyLabel="Không tìm thấy hội viên."
        />
      ) : (
        <Typography.Text type="secondary">
          Tìm hội viên đang bị khóa đặt lớp để gỡ khóa. Thao tác được ghi vào nhật ký.
        </Typography.Text>
      )}
      {members.data?.map((member) => (
        <Card key={member.id} size="small">
          <Typography.Text strong>{member.fullName}</Typography.Text>
          <Typography.Text type="secondary">
            {' '}
            · {member.memberCode} · {member.phone}
          </Typography.Text>
          <div className="class-calendar-actions">
            <Popconfirm
              title={`Gỡ khóa đặt lớp của ${member.fullName}?`}
              okText="Gỡ khóa"
              cancelText="Không"
              onConfirm={() =>
                action.run(
                  () => managerClassApi.unlockBooking(member.id),
                  `${member.fullName} hiện không còn bị khóa đặt lớp.`,
                )
              }
            >
              <Button disabled={action.pending}>Gỡ khóa đặt lớp</Button>
            </Popconfirm>
          </div>
        </Card>
      ))}
    </div>
  )
}
