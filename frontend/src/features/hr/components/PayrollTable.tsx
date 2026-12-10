import { Table, Tag } from 'antd'
import { money, STAFF_ROLE_LABELS } from '../hr-format'
import type { PayrollRow, PayrollStatus, PayrollTotals } from '../types/hr'

const STATUS_TAGS: Record<PayrollStatus, { label: string; color?: string }> = {
  DRAFT: { label: 'Nháp' },
  CONFIRMED: { label: 'Đã chốt', color: 'blue' },
  PAID: { label: 'Đã trả', color: 'green' },
}

const moneyColumn = (title: string, key: keyof PayrollTotals) => ({
  title,
  align: 'right' as const,
  className: 'hr-money',
  render: (_: unknown, row: PayrollRow) => money(row[key]),
})

/**
 * Các cột theo BR-F13-14. Màn rộng: tên và tiêu đề được xuống dòng để thấy cả cột tổng; hẹp hơn 960px thì cuộn ngang
 * trong khung bảng.
 */
export function PayrollTable({ rows, totals }: { rows: PayrollRow[]; totals: PayrollTotals }) {
  return (
    <Table
      rowKey="payrollId"
      dataSource={rows}
      size="small"
      pagination={false}
      scroll={{ x: 960 }}
      columns={[
        { title: 'Mã NV', dataIndex: 'staffCode' },
        { title: 'Họ tên', dataIndex: 'fullName' },
        { title: 'Vai trò', render: (_, row) => STAFF_ROLE_LABELS[row.role] },
        moneyColumn('Lương cứng', 'baseAmount'),
        { title: 'Số ca', align: 'right', dataIndex: 'scheduledShifts' },
        { title: 'Vắng', align: 'right', dataIndex: 'absentShifts' },
        { title: 'Đi muộn', align: 'right', dataIndex: 'lateShifts' },
        { title: 'Về sớm', align: 'right', dataIndex: 'earlyLeaveShifts' },
        { title: 'Buổi PT', align: 'right', dataIndex: 'ptSessionsDone' },
        moneyColumn('Hoa hồng', 'commissionAmount'),
        moneyColumn('Khấu trừ', 'deduction'),
        moneyColumn('Tổng', 'total'),
        {
          title: 'Trạng thái',
          render: (_, row) => (
            <Tag color={STATUS_TAGS[row.status].color}>{STATUS_TAGS[row.status].label}</Tag>
          ),
        },
      ]}
      summary={() => (
        <Table.Summary.Row>
          <Table.Summary.Cell index={0} colSpan={3}>
            <strong>Tổng cộng</strong>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={3} align="right" className="hr-money">
            <strong>{money(totals.baseAmount)}</strong>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={4} colSpan={5} />
          <Table.Summary.Cell index={9} align="right" className="hr-money">
            <strong>{money(totals.commissionAmount)}</strong>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={10} align="right" className="hr-money">
            <strong>{money(totals.deduction)}</strong>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={11} align="right" className="hr-money">
            <strong>{money(totals.total)}</strong>
          </Table.Summary.Cell>
          <Table.Summary.Cell index={12} />
        </Table.Summary.Row>
      )}
    />
  )
}
