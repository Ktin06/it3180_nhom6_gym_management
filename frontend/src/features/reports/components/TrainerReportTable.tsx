import { Table } from 'antd'
import { formatReportVnd } from '../reports-format'
import type { TrainerReportDto } from '../types/reports'

/** Bảng hoạt động và hoa hồng huấn luyện viên trong kỳ (UC-F16.2, BR-F16-06, BR-F16-07). */
export function TrainerReportTable({
  data,
  loading = false,
}: {
  data?: TrainerReportDto
  loading?: boolean
}) {
  return (
    <Table
      rowKey="trainerId"
      loading={loading}
      dataSource={data?.rows ?? []}
      scroll={{ x: 920 }}
      pagination={false}
      locale={{
        emptyText: loading
          ? 'Đang tải báo cáo huấn luyện viên…'
          : 'Không có số liệu trong kỳ đã chọn.',
      }}
      columns={[
        { title: 'Mã NV', dataIndex: 'staffCode', width: 100 },
        { title: 'Họ tên', dataIndex: 'fullName', width: 190 },
        { title: 'PT đã dạy', dataIndex: 'ptDone', width: 105, align: 'right' },
        { title: 'HV vắng', dataIndex: 'ptNoShow', width: 95, align: 'right' },
        { title: 'Chưa xác nhận', dataIndex: 'ptUnconfirmed', width: 120, align: 'right' },
        {
          title: 'Hoa hồng',
          dataIndex: 'commission',
          width: 140,
          align: 'right',
          render: (value: number) => <strong>{formatReportVnd(value)}</strong>,
        },
        { title: 'Buổi lớp đã dạy', dataIndex: 'classSessions', width: 130, align: 'right' },
        { title: 'Lượt đến lớp', dataIndex: 'classAttendances', width: 120, align: 'right' },
      ]}
    />
  )
}
