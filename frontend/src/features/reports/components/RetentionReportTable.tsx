import { Alert, Table } from 'antd'
import { formatReportRate, REPORT_PACKAGE_TYPE_LABELS } from '../reports-format'
import type { ReportPackageType, RetentionReportDto, RetentionRow } from '../types/reports'

/** Bảng tỷ lệ gia hạn theo loại gói và ghi chú pendingWindow (UC-F16.4, BR-F16-09). */
export function RetentionReportTable({
  data,
  loading = false,
}: {
  data?: RetentionReportDto
  loading?: boolean
}) {
  const rows: (RetentionRow & { key: string })[] = data
    ? [
        ...data.rows.map((row) => ({ ...row, key: row.packageType ?? 'UNKNOWN' })),
        { ...data.total, key: 'TOTAL' },
      ]
    : []

  return (
    <div>
      {data?.pendingWindow && (
        <Alert
          type="info"
          showIcon
          title="Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn, tỷ lệ của kỳ này có thể còn tăng."
          style={{ marginBottom: 16 }}
        />
      )}
      <Table
        rowKey="key"
        loading={loading}
        dataSource={rows}
        scroll={{ x: 560 }}
        pagination={false}
        locale={{
          emptyText: loading
            ? 'Đang tải tỷ lệ giữ chân…'
            : 'Không có số liệu trong kỳ đã chọn.',
        }}
        columns={[
          {
            title: 'Loại gói',
            dataIndex: 'packageType',
            width: 200,
            render: (type: ReportPackageType | null) =>
              type === null ? (
                <strong>Tất cả loại gói</strong>
              ) : (
                REPORT_PACKAGE_TYPE_LABELS[type]
              ),
          },
          { title: 'Số gói hết hạn', dataIndex: 'expired', width: 130, align: 'right' },
          { title: 'Đã gia hạn', dataIndex: 'renewed', width: 120, align: 'right' },
          {
            title: 'Tỷ lệ gia hạn',
            dataIndex: 'rate',
            width: 130,
            align: 'right',
            render: (rate: number | null, row) =>
              row.packageType === null ? (
                <strong>{formatReportRate(rate)}</strong>
              ) : (
                formatReportRate(rate)
              ),
          },
        ]}
      />
    </div>
  )
}
