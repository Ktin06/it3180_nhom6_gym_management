import { Alert, Button, Tabs } from 'antd'
import { useContext, useEffect, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import '../../../components/feature-pages.css'
import { errorMessage } from '../../../services/api-error'
import { dashboardApi } from '../../dashboard/api/dashboard'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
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

interface BranchLoadState {
  nonce: number
  branches?: DashboardBranch[]
  error?: unknown
}

interface ReportLoadResult {
  key: string
  tab: ReportType
  data?: ReportPayload
  error?: unknown
}

export interface ReportsPageProps {
  api?: ReportsGateway
  loadBranches?: () => Promise<DashboardBranch[]>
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
  loadBranches = dashboardApi.branches,
  role: roleProp,
  todayVn: todayProp,
  onDownload,
}: ReportsPageProps = {}) {
  const auth = useContext(AuthContext)
  const role: Role | undefined = roleProp ?? auth?.user?.role
  const isChainOwner = role === 'SUPER_ADMIN'
  const isManager = role === 'BRANCH_MANAGER'
  const canAccess = isChainOwner || isManager

  const resolvedToday = todayProp ?? todayVnIso()
  const initialPeriod = defaultReportPeriod(resolvedToday)

  const [activeTab, setActiveTab] = useState<ReportType>('packages')
  const [period, setPeriod] = useState(initialPeriod)
  const [reloadNonce, setReloadNonce] = useState(0)

  const [branchesNonce, setBranchesNonce] = useState(0)
  const [branchLoadState, setBranchLoadState] = useState<BranchLoadState>()
  const [selectedBranchId, setSelectedBranchId] = useState<number>()

  const [loadResult, setLoadResult] = useState<ReportLoadResult>()
  const [exportError, setExportError] = useState<string>()

  useEffect(() => {
    if (!isChainOwner) return
    let active = true
    loadBranches().then(
      (rows) => active && setBranchLoadState({ nonce: branchesNonce, branches: rows }),
      (error: unknown) => active && setBranchLoadState({ nonce: branchesNonce, error }),
    )
    return () => {
      active = false
    }
  }, [branchesNonce, isChainOwner, loadBranches])

  const currentBranches =
    isChainOwner && branchLoadState?.nonce === branchesNonce ? branchLoadState : undefined
  const branches = currentBranches?.branches ?? []
  const defaultBranchId = (branches.find((b) => b.status === 'ACTIVE') ?? branches[0])?.id
  const effectiveBranchId = isChainOwner ? (selectedBranchId ?? defaultBranchId) : undefined
  const loadingBranches = isChainOwner && !currentBranches
  const branchesError = isChainOwner ? currentBranches?.error : undefined

  const waitingForBranch = isChainOwner && effectiveBranchId === undefined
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
      (data) => active && setLoadResult({ key: reqKey, tab: activeTab, data }),
      (error: unknown) => active && setLoadResult({ key: reqKey, tab: activeTab, error }),
    )

    return () => {
      active = false
    }
  }, [activeTab, api, canAccess, effectiveBranchId, period.from, period.to, reqKey, waitingForBranch])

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
  const loading = !waitingForBranch && !currentResult
  const loadError = waitingForBranch ? undefined : currentResult?.error
  const tabData =
    loadResult?.tab === activeTab ? (currentResult?.data ?? loadResult?.data) : undefined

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
          <p>Phân tích doanh thu theo gói, hiệu suất huấn luyện viên, lấp đầy lớp và tỷ lệ gia hạn.</p>
        </div>
        <ExportButtons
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
          isChainOwner={isChainOwner}
          branches={branches}
          branchId={effectiveBranchId}
          loadingBranches={loadingBranches}
          onBranchChange={(branchId) => {
            setSelectedBranchId(branchId)
            setExportError(undefined)
          }}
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

        {Boolean(branchesError) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(branchesError)}
            action={
              <Button size="small" onClick={() => setBranchesNonce((n) => n + 1)}>
                Thử lại
              </Button>
            }
            style={{ marginBottom: 16 }}
          />
        )}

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
              children: (
                <div aria-busy={loading}>
                  <PackageRevenueChart
                    rows={
                      activeTab === 'packages' && tabData
                        ? (tabData as PackageReportDto).rows
                        : []
                    }
                    loading={loading}
                  />
                  <PackageReportTable
                    data={activeTab === 'packages' ? (tabData as PackageReportDto | undefined) : undefined}
                    loading={loading}
                  />
                </div>
              ),
            },
            {
              key: 'trainers',
              label: 'Theo huấn luyện viên',
              children: (
                <div aria-busy={loading}>
                  <TrainerReportTable
                    data={activeTab === 'trainers' ? (tabData as TrainerReportDto | undefined) : undefined}
                    loading={loading}
                  />
                </div>
              ),
            },
            {
              key: 'classes',
              label: 'Theo lớp',
              children: (
                <div aria-busy={loading}>
                  <ClassReportTable
                    data={activeTab === 'classes' ? (tabData as ClassReportDto | undefined) : undefined}
                    loading={loading}
                  />
                </div>
              ),
            },
            {
              key: 'retention',
              label: 'Tỷ lệ giữ chân',
              children: (
                <div aria-busy={loading}>
                  <RetentionReportTable
                    data={activeTab === 'retention' ? (tabData as RetentionReportDto | undefined) : undefined}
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
