import { Table, Tag } from 'antd'
import { formatReportVnd, REPORT_PACKAGE_TYPE_LABELS } from '../reports-format'
import type { PackageReportDto, ReportPackageType } from '../types/reports'

/** Bảng doanh thu theo gói kèm ba dòng tổng theo loại và Tổng cộng (BR-F16-04, BR-F16-05). */
export function PackageReportTable({
  data,
  loading = false,
}: {
  data?: PackageReportDto
  loading?: boolean
}) {
  const totals = data?.totals
  const hasOtherRevenue = Boolean(
    totals &&
    data.rows.length === 0 &&
    (totals.productRevenue > 0 || totals.transferFeeRevenue > 0 || totals.total > 0),
  )

  return (
    <div>
      <Table
        rowKey="packageId"
        loading={loading}
        dataSource={data?.rows ?? []}
        scroll={{ x: 820 }}
        pagination={false}
        locale={{
          emptyText: loading
            ? 'Đang tải báo cáo theo gói…'
            : hasOtherRevenue
              ? 'Không bán gói tập nào trong kỳ đã chọn.'
              : 'Không có số liệu trong kỳ đã chọn.',
        }}
        columns={[
          { title: 'Mã gói', dataIndex: 'packageCode', width: 120 },
          { title: 'Tên gói', dataIndex: 'packageName', width: 200 },
          {
            title: 'Loại gói',
            dataIndex: 'packageType',
            width: 150,
            render: (type: ReportPackageType) => (
              <Tag color={type === 'PT' ? 'purple' : type === 'TIME' ? 'blue' : 'cyan'}>
                {REPORT_PACKAGE_TYPE_LABELS[type]}
              </Tag>
            ),
          },
          { title: 'Số lượt bán', dataIndex: 'quantity', width: 110, align: 'right' },
          {
            title: 'Trước giảm',
            dataIndex: 'grossAmount',
            width: 130,
            align: 'right',
            render: (value: number) => formatReportVnd(value),
          },
          {
            title: 'Giảm giá',
            dataIndex: 'discountAmount',
            width: 120,
            align: 'right',
            render: (value: number) => formatReportVnd(value),
          },
          {
            title: 'Doanh thu',
            dataIndex: 'revenue',
            width: 140,
            align: 'right',
            render: (value: number) => <strong>{formatReportVnd(value)}</strong>,
          },
        ]}
      />
      {totals && (
        <div className="report-totals-grid" aria-label="Tổng doanh thu theo loại">
          <div className="report-total-item">
            <span className="report-total-label">Gói tập</span>
            <span className="report-total-amount">{formatReportVnd(totals.packageRevenue)}</span>
          </div>
          <div className="report-total-item">
            <span className="report-total-label">Bán hàng</span>
            <span className="report-total-amount">{formatReportVnd(totals.productRevenue)}</span>
          </div>
          <div className="report-total-item">
            <span className="report-total-label">Phí chuyển nhượng</span>
            <span className="report-total-amount">
              {formatReportVnd(totals.transferFeeRevenue)}
            </span>
          </div>
          <div className="report-total-item is-grand">
            <span className="report-total-label">Tổng cộng</span>
            <span className="report-total-amount">{formatReportVnd(totals.total)}</span>
          </div>
        </div>
      )}
    </div>
  )
}
