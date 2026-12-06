import { Table } from 'antd'
import { formatReportRate } from '../reports-format'
import type { ClassReportDto } from '../types/reports'

/** Bảng mức lấp đầy và tỷ lệ có mặt theo loại lớp (UC-F16.3, BR-F16-08). */
export function ClassReportTable({
  data,
  loading = false,
}: {
  data?: ClassReportDto
  loading?: boolean
}) {
  return (
    <Table
      rowKey="classTypeId"
      loading={loading}
      dataSource={data?.rows ?? []}
      scroll={{ x: 940 }}
      pagination={false}
      locale={{
        emptyText: loading ? 'Đang tải báo cáo theo lớp…' : 'Không có số liệu trong kỳ đã chọn.',
      }}
      columns={[
        { title: 'Loại lớp', dataIndex: 'classTypeName', width: 170 },
        { title: 'Số buổi', dataIndex: 'sessions', width: 90, align: 'right' },
        { title: 'Buổi bị hủy', dataIndex: 'cancelledSessions', width: 105, align: 'right' },
        { title: 'Tổng chỗ', dataIndex: 'capacity', width: 95, align: 'right' },
        { title: 'Lượt đặt', dataIndex: 'bookings', width: 95, align: 'right' },
        { title: 'Có mặt', dataIndex: 'attended', width: 90, align: 'right' },
        { title: 'Vắng', dataIndex: 'noShow', width: 85, align: 'right' },
        {
          title: 'Tỷ lệ lấp đầy',
          dataIndex: 'fillRate',
          width: 120,
          align: 'right',
          render: (rate: number | null) => formatReportRate(rate),
        },
        {
          title: 'Tỷ lệ có mặt',
          dataIndex: 'attendanceRate',
          width: 120,
          align: 'right',
          render: (rate: number | null) => formatReportRate(rate),
        },
      ]}
    />
  )
}
