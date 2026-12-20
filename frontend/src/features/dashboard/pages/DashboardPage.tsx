import { ReloadOutlined } from '@ant-design/icons'
import { Alert, App, Button, Card, Skeleton, Typography } from 'antd'
import { useContext, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import { RequireSingleBranch } from '../../../components/RequireSingleBranch'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { canOpen } from '../../../routes/route-access'
import { errorMessage } from '../../../services/api-error'
import { checkinsApi } from '../../checkins/api/checkins'
import { dashboardApi } from '../api/dashboard'
import { ExpiringMembershipsTable } from '../components/ExpiringMembershipsTable'
import { HourlyCheckinChart } from '../components/HourlyCheckinChart'
import { LatestCheckinsTable } from '../components/LatestCheckinsTable'
import { formatRevenueShare, vndFormat } from '../dashboard-format'
import type {
  DashboardGateway,
  DashboardStats,
  ExpiringMembership,
  HourlyCheckin,
  LatestCheckin,
} from '../types/dashboard'
import '../../../components/feature-pages.css'
import './DashboardPage.css'

/** Chu kỳ tự tải lại dữ liệu Dashboard trong nền khi tab đang hiển thị (SRS F6, BR-F6.1). */
export const DASHBOARD_REFRESH_INTERVAL_MS = 30_000
const DEFAULT_EXPIRING_LIMIT = 10
const MAX_EXPIRING_LIMIT = 100

interface DashboardSnapshot {
  stats: DashboardStats
  hourly: HourlyCheckin[]
  expiring: ExpiringMembership[]
  latest: LatestCheckin[]
}

interface DashboardRequest {
  nonce: number
  silent: boolean
  expiringLimit: number
}

interface CheckoutLock {
  checkinId: number
  untilNonce: number | null
}

export interface DashboardPageProps {
  api?: DashboardGateway
  loadAvatar?: (memberId: number) => Promise<Blob>
  role?: Role
  refreshIntervalMs?: number
}

interface DashboardContentProps {
  api: DashboardGateway
  branchId?: number
  canCheckout: boolean
  canRenew: boolean
  loadAvatar?: (memberId: number) => Promise<Blob>
  refreshIntervalMs: number
}

function DashboardContent({
  api,
  branchId,
  canCheckout,
  canRenew,
  loadAvatar,
  refreshIntervalMs,
}: DashboardContentProps) {
  const { message } = App.useApp()
  const navigate = useNavigate()

  const nonceRef = useRef(0)
  const inFlightRef = useRef(false)
  const [request, setRequest] = useState<DashboardRequest>({
    nonce: 0,
    silent: false,
    expiringLimit: DEFAULT_EXPIRING_LIMIT,
  })
  const [result, setResult] = useState<{
    nonce: number
    data?: DashboardSnapshot
    error?: unknown
  }>()
  const [checkoutLock, setCheckoutLock] = useState<CheckoutLock | null>(null)
  const [checkoutNotice, setCheckoutNotice] = useState<{
    type: 'success' | 'error'
    text: string
  } | null>(null)

  function triggerReload(silent: boolean, nextExpiringLimit?: number) {
    const nextNonce = ++nonceRef.current
    setRequest((prev) => ({
      nonce: nextNonce,
      silent,
      expiringLimit: nextExpiringLimit ?? prev.expiringLimit,
    }))
    return nextNonce
  }

  useEffect(() => {
    let active = true
    inFlightRef.current = true

    Promise.all([
      api.stats(branchId),
      api.hourlyCheckins(branchId),
      api.expiringMemberships({ branchId, limit: request.expiringLimit }),
      api.latestCheckins({ branchId, limit: 10 }),
    ]).then(
      ([statsData, hourlyData, expiringData, latestData]) => {
        if (!active) return
        inFlightRef.current = false
        setResult({
          nonce: request.nonce,
          data: {
            stats: statsData,
            hourly: hourlyData,
            expiring: expiringData,
            latest: latestData,
          },
        })
        setCheckoutLock((lock) =>
          lock && lock.untilNonce !== null && request.nonce >= lock.untilNonce ? null : lock,
        )
      },
      (error: unknown) => {
        if (!active) return
        inFlightRef.current = false
        setResult((prev) => ({
          nonce: request.nonce,
          data: request.silent ? prev?.data : undefined,
          error,
        }))
        setCheckoutLock((lock) =>
          lock && lock.untilNonce !== null && request.nonce >= lock.untilNonce ? null : lock,
        )
      },
    )

    return () => {
      active = false
      inFlightRef.current = false
    }
  }, [api, branchId, request])

  useEffect(() => {
    if (refreshIntervalMs <= 0) return
    let timerId: number | undefined

    const start = () => {
      if (timerId !== undefined || document.visibilityState === 'hidden') return
      timerId = window.setInterval(() => {
        if (document.visibilityState === 'hidden' || inFlightRef.current) return
        triggerReload(true)
      }, refreshIntervalMs)
    }

    const stop = () => {
      if (timerId !== undefined) {
        window.clearInterval(timerId)
        timerId = undefined
      }
    }

    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') {
        stop()
      } else {
        start()
      }
    }

    start()
    document.addEventListener('visibilitychange', onVisibilityChange)
    return () => {
      stop()
      document.removeEventListener('visibilitychange', onVisibilityChange)
    }
  }, [refreshIntervalMs])

  const loading = !request.silent && result?.nonce !== request.nonce
  const loadError = result?.error
  const snapshot = result?.data
  const stats = snapshot?.stats
  const checkoutBusyId = checkoutLock?.checkinId ?? null

  async function handleQuickCheckout(item: LatestCheckin) {
    if (!canCheckout || checkoutLock !== null) return
    setCheckoutLock({ checkinId: item.checkinId, untilNonce: null })
    setCheckoutNotice(null)
    try {
      const checkoutResult = await checkinsApi.checkout(item.checkinId)
      const successText = `${checkoutResult.message} (${item.fullName} · ${checkoutResult.durationMinutes} phút)`
      setCheckoutNotice({ type: 'success', text: successText })
      void message?.success?.(checkoutResult.message)
      const nextNonce = triggerReload(false)
      setCheckoutLock({ checkinId: item.checkinId, untilNonce: nextNonce })
    } catch (cause) {
      setCheckoutNotice({ type: 'error', text: errorMessage(cause) })
      setCheckoutLock(null)
    }
  }

  function handleRenew(item: ExpiringMembership) {
    navigate('/ban-goi', {
      state: {
        prefillMember: {
          id: item.memberId,
          memberCode: item.memberCode,
          fullName: item.fullName,
          phone: item.phone,
          status: 'ACTIVE' as const,
        },
      },
    })
  }

  return (
    <>
      <div className="dashboard-controls" style={{ justifyContent: 'flex-end', marginBottom: 16 }}>
        <Button
          icon={<ReloadOutlined />}
          loading={loading}
          onClick={() => triggerReload(false)}
          style={{ minHeight: 36 }}
        >
          Tải lại
        </Button>
      </div>

      {Boolean(loadError) && (
        <Alert
          type="error"
          showIcon
          title={errorMessage(loadError)}
          action={
            <Button size="small" onClick={() => triggerReload(false)}>
              Thử lại
            </Button>
          }
          style={{ marginBottom: 16 }}
        />
      )}

      {checkoutNotice && (
        <Alert
          type={checkoutNotice.type}
          showIcon
          closable
          data-testid="checkout-notice"
          title={checkoutNotice.text}
          onClose={() => setCheckoutNotice(null)}
          style={{ marginBottom: 16 }}
        />
      )}

      {!snapshot && loading ? (
        <>
          <div className="dashboard-kpi-grid">
            <Card className="dashboard-kpi-card" data-testid="kpi-currently-in-gym">
              <div className="dashboard-kpi-title">
                <span>Hội viên đang tập</span>
                <span className="dashboard-live-dot" aria-hidden="true" />
              </div>
              <Skeleton.Input active size="small" />
            </Card>
            <Card className="dashboard-kpi-card" data-testid="kpi-today-checkins">
              <div className="dashboard-kpi-title">
                <span>Lượt check-in hôm nay</span>
              </div>
              <Skeleton.Input active size="small" />
            </Card>
            <Card className="dashboard-kpi-card" data-testid="kpi-today-revenue">
              <div className="dashboard-kpi-title">
                <span>Doanh thu hôm nay</span>
              </div>
              <Skeleton.Input active size="small" />
            </Card>
            <Card className="dashboard-kpi-card" data-testid="kpi-expiring-packages">
              <div className="dashboard-kpi-title">
                <span>Gói sắp hết</span>
              </div>
              <Skeleton.Input active size="small" />
            </Card>
          </div>
          <HourlyCheckinChart data={[]} loading />
        </>
      ) : snapshot && stats ? (
        <>
          <div className="dashboard-kpi-grid">
            <Card className="dashboard-kpi-card" data-testid="kpi-currently-in-gym">
              <div className="dashboard-kpi-title">
                <span>Hội viên đang tập</span>
                <span className="dashboard-live-dot" aria-hidden="true" />
              </div>
              <div className="dashboard-kpi-value">{stats.currentlyInGym}</div>
              <div className="dashboard-kpi-sub">Đang có mặt chưa check-out</div>
            </Card>

            <Card className="dashboard-kpi-card" data-testid="kpi-today-checkins">
              <div className="dashboard-kpi-title">
                <span>Lượt check-in hôm nay</span>
              </div>
              <div className="dashboard-kpi-value">{stats.todayCheckinCount}</div>
              <div className="dashboard-kpi-sub">Tổng lượt vào phòng tập trong ngày</div>
            </Card>

            <Card className="dashboard-kpi-card" data-testid="kpi-today-revenue">
              <div className="dashboard-kpi-title">
                <span>Doanh thu hôm nay</span>
              </div>
              <div className="dashboard-kpi-value">{vndFormat.format(stats.todayRevenue)}</div>
              <div className="dashboard-kpi-sub">
                <span>
                  Tiền mặt: {vndFormat.format(stats.cashRevenue)} (
                  {formatRevenueShare(stats.cashRevenue, stats.todayRevenue)})
                </span>
                <span>
                  Chuyển khoản: {vndFormat.format(stats.transferRevenue)} (
                  {formatRevenueShare(stats.transferRevenue, stats.todayRevenue)})
                </span>
              </div>
            </Card>

            <Card className="dashboard-kpi-card" data-testid="kpi-expiring-packages">
              <div className="dashboard-kpi-title">
                <span>Gói sắp hết</span>
              </div>
              <div className="dashboard-kpi-value is-warning">{stats.expiringPackagesCount}</div>
              <div className="dashboard-kpi-sub">
                <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                  Sắp hết hạn 7 ngày hoặc sắp hết buổi
                </Typography.Text>
              </div>
            </Card>
          </div>

          <HourlyCheckinChart data={snapshot.hourly} loading={false} />

          <div className="dashboard-tables-grid">
            <LatestCheckinsTable
              items={snapshot.latest}
              loading={false}
              canCheckout={canCheckout}
              checkoutBusyId={checkoutBusyId}
              onQuickCheckout={(item) => void handleQuickCheckout(item)}
              loadAvatar={loadAvatar}
            />

            <ExpiringMembershipsTable
              items={snapshot.expiring}
              totalCount={stats.expiringPackagesCount}
              loading={false}
              canLoadMore={
                stats.expiringPackagesCount > snapshot.expiring.length &&
                request.expiringLimit < MAX_EXPIRING_LIMIT
              }
              loadingMore={loading && request.expiringLimit > DEFAULT_EXPIRING_LIMIT}
              onLoadMore={() => triggerReload(false, MAX_EXPIRING_LIMIT)}
              canRenew={canRenew}
              onRenew={handleRenew}
              loadAvatar={loadAvatar}
            />
          </div>
        </>
      ) : null}
    </>
  )
}

/**
 * Màn hình Dashboard cơ bản theo chi nhánh (F6 – S2-12.2):
 * - Lễ tân và quản lý chi nhánh: tự tải dữ liệu chi nhánh mình, không có ô chọn chi nhánh.
 * - Chủ chuỗi (SUPER_ADMIN): dùng ô chọn chi nhánh chung trên thanh trên (M-18b, useSelectedBranch +
 *   RequireSingleBranch); khi đang chọn Toàn chuỗi thì hiện lời nhắc và chưa gọi 4 API số liệu.
 * - Tự tải lại âm thầm mỗi 30 giây khi tab đang mở, dừng khi tab bị ẩn.
 * - Check-out nhanh dùng lại checkinsApi.checkout trong features/checkins/api/checkins.ts.
 */
export function DashboardPage({
  api = dashboardApi,
  loadAvatar,
  role: roleProp,
  refreshIntervalMs = DASHBOARD_REFRESH_INTERVAL_MS,
}: DashboardPageProps) {
  const auth = useContext(AuthContext)
  const { branchId } = useSelectedBranch()

  const role: Role = roleProp ?? auth?.user?.role ?? 'RECEPTIONIST'
  const isSuperAdmin = role === 'SUPER_ADMIN'
  const canCheckout = role === 'RECEPTIONIST' || role === 'BRANCH_MANAGER'
  const canRenew = canOpen(role, '/ban-goi')

  return (
    <section className="feature-page" aria-labelledby="dashboard-heading">
      <div className="feature-heading">
        <div>
          <h2 id="dashboard-heading">Dashboard vận hành trong ngày</h2>
          <p>Theo dõi hội viên đang tập, mật độ check-in theo giờ, doanh thu và gói sắp hết.</p>
        </div>
      </div>

      {isSuperAdmin ? (
        <RequireSingleBranch>
          <DashboardContent
            key={branchId ?? 'none'}
            branchId={branchId ?? undefined}
            api={api}
            loadAvatar={loadAvatar}
            canCheckout={canCheckout}
            canRenew={canRenew}
            refreshIntervalMs={refreshIntervalMs}
          />
        </RequireSingleBranch>
      ) : (
        <DashboardContent
          api={api}
          loadAvatar={loadAvatar}
          canCheckout={canCheckout}
          canRenew={canRenew}
          refreshIntervalMs={refreshIntervalMs}
        />
      )}
    </section>
  )
}
