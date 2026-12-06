import { Button, Card, Input, Popconfirm, Typography } from 'antd'
import { membersApi } from '../../members/api/members'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { ClassQueryState } from '../ClassCalendar'
import { besideTrigger, useClassActions } from '../class-actions'
import { managerClassApi } from '../manager-class-api'
import { ClassNotices } from './ClassNotices'

async function findMembers(keyword: string) {
  if (!keyword) return []
  return (await membersApi.list({ keyword, page: 0, size: 10 })).content
}

export function BookingUnlockTab() {
  const members = useRemoteQuery(findMembers, '' as string)
  const { actions, ledger, busy } = useClassActions('booking-locks')

  return (
    <div className="class-calendar-page">
      <Input.Search
        size="large"
        aria-label="Tìm hội viên"
        placeholder="Tên, mã hội viên hoặc số điện thoại"
        enterButton="Tìm"
        onSearch={(value) => members.changeQuery(value.trim())}
      />
      <ClassNotices actions={actions} ledger={ledger} />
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
              getPopupContainer={besideTrigger}
              disabled={busy}
              onConfirm={() => {
                // Không trả promise: hộp thoại đóng ngay, nút của dòng quay cho tới khi có kết quả.
                void actions.run({
                  row: member.id,
                  what: 'unlock',
                  title: `Lượt gỡ khóa đặt lớp của ${member.fullName} (${member.memberCode})`,
                  action: () => managerClassApi.unlockBooking(member.id),
                  success: `${member.fullName} hiện không còn bị khóa đặt lớp.`,
                })
              }}
            >
              <Button
                loading={ledger.pending?.row === member.id}
                disabled={busy && ledger.pending?.row !== member.id}
              >
                Gỡ khóa đặt lớp
              </Button>
            </Popconfirm>
          </div>
        </Card>
      ))}
    </div>
  )
}
