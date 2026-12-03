import type { ReportPackageType, ReportType } from './types/reports'

export const MAX_REPORT_DAYS = 366

export const REPORT_PACKAGE_TYPE_LABELS: Record<ReportPackageType, string> = {
  TIME: 'Theo thời gian',
  SESSION: 'Theo buổi',
  PT: 'Huấn luyện cá nhân',
}

export const REPORT_TYPE_SLUG: Record<ReportType, string> = {
  packages: 'theo-goi',
  trainers: 'theo-huan-luyen-vien',
  classes: 'theo-lop',
  retention: 'giu-chan',
}

const vnIntegerFormat = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 0 })
const vnRateFormat = new Intl.NumberFormat('vi-VN', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
})
const vnDateKeyFormat = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' })

export function formatReportVnd(amount: number): string {
  return `${vnIntegerFormat.format(amount)} đ`
}

export function formatReportRate(rate: number | null): string {
  return rate === null ? '—' : `${vnRateFormat.format(rate)}%`
}

export function todayVnIso(now = new Date()): string {
  return vnDateKeyFormat.format(now)
}

export function defaultReportPeriod(todayVn: string): { from: string; to: string } {
  return {
    from: `${todayVn.slice(0, 8)}01`,
    to: todayVn,
  }
}

function parseIsoDayUtcMillis(isoDate: string): number | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(isoDate)
  if (!m) return null
  const year = Number(m[1])
  const month = Number(m[2])
  const day = Number(m[3])
  const ms = Date.UTC(year, month - 1, day)
  const check = new Date(ms)
  if (
    check.getUTCFullYear() !== year ||
    check.getUTCMonth() !== month - 1 ||
    check.getUTCDate() !== day
  ) {
    return null
  }
  return ms
}

/** Kiểm tra kỳ báo cáo theo đúng thứ tự của BR-F16-02. */
export function validateReportPeriod(from: string, to: string, todayVn: string): string | null {
  const fromMs = parseIsoDayUtcMillis(from)
  const toMs = parseIsoDayUtcMillis(to)
  if (fromMs === null || toMs === null) {
    return 'Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.'
  }
  if (from > to) {
    return 'Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.'
  }
  if (to > todayVn) {
    return 'Ngày kết thúc không được sau hôm nay.'
  }
  const inclusiveDays = Math.round((toMs - fromMs) / 86_400_000) + 1
  if (inclusiveDays > MAX_REPORT_DAYS) {
    return 'Kỳ báo cáo tối đa 366 ngày.'
  }
  return null
}
