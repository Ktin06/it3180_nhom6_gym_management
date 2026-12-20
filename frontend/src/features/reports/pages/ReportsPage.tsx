import { Alert, Button, Tabs } from 'antd'
import { useContext, useEffect, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import '../../../components/feature-pages.css'
import { errorMessage } from '../../../services/api-error'
import { reportsApi } from '../api/reports-api'
import { ClassReportTable } from '../components/ClassReportTable'
import { ExportButtons } from '../components/ExportButtons'
import { PackageReportTable } from '../components/PackageReportTable'
import { PackageRevenueChart } from '../components/PackageRevenueChart'
import { ReportFilter } from '../components/ReportFilter'
import { RetentionReportTable } from '../components/RetentionReportTable'
import { TrainerReportTable } from '../components/TrainerReportTable'
import { defaultReportPeriod, todayVnIso } from '../reports-format'
import type {
  ClassReportDto,
  PackageReportDto,
  ReportsGateway,
  ReportType,
  RetentionReportDto,
  TrainerReportDto,
} from '../types/reports'
import './ReportsPage.css'

type ReportPayload = PackageReportDto | TrainerReportDto | ClassReportDto | RetentionReportDto

interface ReportLoadResult {
  key: string
  tab: ReportType
  branchId?: number
  data?: ReportPayload
  error?: unknown
}

export interface ReportsPageProps {
  api?: ReportsGateway
  role?: Role
  todayVn?: string
  onDownload?: (blob: Blob, filename: string) => void
}

/**
 * Màn hình báo cáo nâng cao 4 tab kèm biểu đồ và xuất Excel/PDF (F16, M-16 `/bao-cao`).
 * Chỉ dành cho Quản lý chi nhánh và Chủ chuỗi (BR-F16-01).
 */
export function ReportsPage({
  api = reportsApi,
  role: roleProp,
  todayVn: todayProp,
  onDownload,
}: ReportsPageProps = {}) {
  const auth = useContext(AuthContext)
  const role: Role | undefined = roleProp ?? auth?.user?.role
  const isChainOwner = role === 'SUPER_ADMIN'
  const isManager = role === 'BRANCH_MANAGER'
  const canAccess = isChainOwner || isManager
  const scope = useSelectedBranch()
  const effectiveBranchId = isChainOwner ? (scope.branchId ?? undefined) : undefined
  const waitingForBranch = isChainOwner && scope.loading

  const resolvedToday = todayProp ?? todayVnIso()
  const initialPeriod = defaultReportPeriod(resolvedToday)

  const [activeTab, setActiveTab] = useState<ReportType>('packages')
  const [period, setPeriod] = useState(initialPeriod)
  const [reloadNonce, setReloadNonce] = useState(0)

  const [loadResult, setLoadResult] = useState<ReportLoadResult>()
  const [exportNotice, setExportNotice] = useState<{ branchId?: number; text: string }>()
  const exportError = exportNotice?.branchId === effectiveBranchId ? exportNotice?.text : undefined
  const setExportError = (text: string | undefined) =>
    setExportNotice(text ? { branchId: effectiveBranchId, text } : undefined)
  const reqKey = JSON.stringify({
    tab: activeTab,
    from: period.from,
    to: period.to,
    branchId: effectiveBranchId ?? null,
    nonce: reloadNonce,
  })

  useEffect(() => {
    if (!canAccess || waitingForBranch) return
    let active = true
    const query = {
      from: period.from,
      to: period.to,
      ...(effectiveBranchId !== undefined ? { branchId: effectiveBranchId } : {}),
    }

    const requestPromise: Promise<ReportPayload> =
      activeTab === 'packages'
        ? api.packages(query)
        : activeTab === 'trainers'
          ? api.trainers(query)
          : activeTab === 'classes'
            ? api.classes(query)
            : api.retention(query)

    requestPromise.then(
      (data) =>
        active && setLoadResult({ key: reqKey, tab: activeTab, branchId: effectiveBranchId, data }),
      (error: unknown) =>
        active &&
        setLoadResult({ key: reqKey, tab: activeTab, branchId: effectiveBranchId, error }),
    )

    return () => {
      active = false
    }
  }, [
    activeTab,
    api,
    canAccess,
    effectiveBranchId,
    period.from,
    period.to,
    reqKey,
    waitingForBranch,
  ])

  if (!canAccess) {
    return (
      <section className="feature-page" aria-labelledby="reports-denied-heading">
        <h2 id="reports-denied-heading">Báo cáo nâng cao</h2>
        <Alert
          type="error"
          showIcon
          title="Bạn không có quyền truy cập trang báo cáo."
          description="Chỉ quản lý chi nhánh và chủ chuỗi mới được xem và xuất báo cáo."
        />
      </section>
    )
  }

  const currentResult = loadResult?.key === reqKey ? loadResult : undefined
  const loading = waitingForBranch || !currentResult
  const loadError = waitingForBranch ? undefined : currentResult?.error
  const tabData =
    !loadError && loadResult?.tab === activeTab && loadResult.branchId === effectiveBranchId
      ? (currentResult?.data ?? loadResult.data)
      : undefined
  const packageData =
    activeTab === 'packages' ? (tabData as PackageReportDto | undefined) : undefined
  const hasOtherPackageRevenue = Boolean(
    packageData &&
    packageData.rows.length === 0 &&
    (packageData.totals.productRevenue > 0 ||
      packageData.totals.transferFeeRevenue > 0 ||
      packageData.totals.total > 0),
  )

  const activeQuery = {
    from: period.from,
    to: period.to,
    ...(effectiveBranchId !== undefined ? { branchId: effectiveBranchId } : {}),
  }

  return (
    <section className="feature-page" aria-labelledby="reports-heading">
      <div className="feature-heading">
        <div>
          <h2 id="reports-heading">Báo cáo nâng cao</h2>
          <p>
            Phân tích doanh thu theo gói, hiệu suất huấn luyện viên, lấp đầy lớp và tỷ lệ gia hạn.
          </p>
        </div>
        <ExportButtons
          key={effectiveBranchId ?? 'chain'}
          reportType={activeTab}
          query={activeQuery}
          disabled={waitingForBranch}
          api={api}
          onDownload={onDownload}
          onError={setExportError}
        />
      </div>

      {import.meta.env.DEV && import.meta.env.VITE_F16_MOCK === 'true' && (
        <Alert
          type="warning"
          showIcon
          title="Dữ liệu minh họa"
          description="Đang chạy chế độ dữ liệu giả (VITE_F16_MOCK=true)."
          style={{ marginBottom: 16 }}
        />
      )}

      <div className="feature-content">
        <ReportFilter
          from={period.from}
          to={period.to}
          todayVn={resolvedToday}
          onApply={(from, to) => {
            setExportError(undefined)
            setPeriod({ from, to })
            setReloadNonce((n) => n + 1)
          }}
          onReload={() => {
            setExportError(undefined)
            setReloadNonce((n) => n + 1)
          }}
        />

        {Boolean(loadError) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(loadError)}
            action={
              <Button size="small" onClick={() => setReloadNonce((n) => n + 1)}>
                Thử lại
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

        {exportError && (
          <Alert
            type="error"
            showIcon
            title={exportError}
            action={
              <Button size="small" onClick={() => setExportError(undefined)}>
                Đóng
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

        <Tabs
          activeKey={activeTab}
          onChange={(key) => {
            setExportError(undefined)
            setActiveTab(key as ReportType)
          }}
          items={[
            {
              key: 'packages',
              label: 'Theo gói',
              children: loadError ? null : (
                <div aria-busy={loading}>
                  <PackageRevenueChart
                    rows={packageData?.rows ?? []}
                    loading={loading}
                    hasOtherRevenue={hasOtherPackageRevenue}
                  />
                  <PackageReportTable data={packageData} loading={loading} />
                </div>
              ),
            },
            {
              key: 'trainers',
              label: 'Theo huấn luyện viên',
              children: loadError ? null : (
                <div aria-busy={loading}>
                  <TrainerReportTable
                    data={
                      activeTab === 'trainers'
                        ? (tabData as TrainerReportDto | undefined)
                        : undefined
                    }
                    loading={loading}
                  />
                </div>
              ),
            },
            {
              key: 'classes',
              label: 'Theo lớp',
              children: loadError ? null : (
                <div aria-busy={loading}>
                  <ClassReportTable
                    data={
                      activeTab === 'classes' ? (tabData as ClassReportDto | undefined) : undefined
                    }
                    loading={loading}
                  />
                </div>
              ),
            },
            {
              key: 'retention',
              label: 'Tỷ lệ giữ chân',
              children: loadError ? null : (
                <div aria-busy={loading}>
                  <RetentionReportTable
                    data={
                      activeTab === 'retention'
                        ? (tabData as RetentionReportDto | undefined)
                        : undefined
                    }
                    loading={loading}
                  />
                </div>
              ),
            },
          ]}
        />
      </div>
    </section>
  )
}
