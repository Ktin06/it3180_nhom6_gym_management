import { Button, Table } from 'antd'
import { money, STAFF_ROLE_LABELS } from '../hr-format'
import type { StaffMember } from '../types/hr'

export function StaffSalaryTable({
  staff,
  state,
  onEdit,
}: {
  staff: StaffMember[]
  /** Dòng đang gửi hay đang chờ danh sách mới. */
  state: (id: number) => { sending?: string; locked?: boolean }
  onEdit: (member: StaffMember) => void
}) {
  return (
    <Table
      rowKey="id"
      dataSource={staff}
      pagination={false}
      scroll={{ x: 'max-content' }}
      columns={[
        { title: 'Mã NV', dataIndex: 'staffCode' },
        { title: 'Họ tên', dataIndex: 'fullName' },
        { title: 'Vai trò', render: (_, member) => STAFF_ROLE_LABELS[member.role] },
        { title: 'Số điện thoại', render: (_, member) => member.phone ?? '' },
        { title: 'Lương cứng', align: 'right', render: (_, member) => money(member.baseSalary) },
        {
          title: 'Hoa hồng',
          align: 'right',
          render: (_, member) =>
            member.commissionPercent === null
              ? '—'
              : `${String(member.commissionPercent).replace('.', ',')}%`,
        },
        {
          title: 'Thao tác',
          render: (_, member) => {
            if (!member.canEditSalary) return null
            const { sending, locked } = state(member.id)
            return (
              <Button
                loading={sending !== undefined}
                disabled={locked && sending === undefined}
                onClick={() => onEdit(member)}
              >
                Sửa lương
              </Button>
            )
          },
        },
      ]}
    />
  )
}
