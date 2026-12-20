import { Card, Empty, Skeleton, Typography } from 'antd'
import { formatReportVnd } from '../reports-format'
import type { PackageReportRow } from '../types/reports'

/** Biểu đồ cột ngang doanh thu theo gói vẽ bằng div và CSS thuần (BR-F16-12). */
export function PackageRevenueChart({
  rows,
  loading = false,
  hasOtherRevenue = false,
}: {
  rows: PackageReportRow[]
  loading?: boolean
  hasOtherRevenue?: boolean
}) {
  const maxRevenue = rows.reduce((max, row) => (row.revenue > max ? row.revenue : max), 0)

  return (
    <Card
      title="Biểu đồ doanh thu theo gói"
      extra={
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          Đơn vị: VND
        </Typography.Text>
      }
      className="report-chart-card"
    >
      {loading ? (
        <Skeleton active paragraph={{ rows: 3 }} />
      ) : rows.length === 0 ? (
        <Empty
          description={
            hasOtherRevenue
              ? 'Không có doanh thu gói tập trong kỳ đã chọn.'
              : 'Không có số liệu trong kỳ đã chọn.'
          }
        />
      ) : (
        <div
          className="report-chart-list"
          data-testid="package-revenue-chart"
          role="region"
          aria-label="Biểu đồ doanh thu theo gói"
        >
          {rows.map((row) => {
            const widthPercent =
              maxRevenue > 0 ? Math.max(Math.round((row.revenue / maxRevenue) * 100), 4) : 0
            const isTop = maxRevenue > 0 && row.revenue === maxRevenue
            return (
              <div
                key={row.packageId}
                className="report-chart-row"
                data-testid={`package-bar-${row.packageCode}`}
              >
                <span className="report-chart-name">{row.packageName}</span>
                <div className="report-chart-track">
                  <div
                    className={`report-chart-fill${isTop ? ' is-top' : ''}`}
                    style={{ width: `${widthPercent}%` }}
                  />
                </div>
                <span className="report-chart-value">{formatReportVnd(row.revenue)}</span>
              </div>
            )
          })}
        </div>
      )}
    </Card>
  )
}
