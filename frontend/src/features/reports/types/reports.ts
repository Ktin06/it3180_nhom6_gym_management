export type ReportPackageType = 'TIME' | 'SESSION' | 'PT'
export type ReportType = 'packages' | 'trainers' | 'classes' | 'retention'
export type ExportFormat = 'xlsx' | 'pdf'

export interface ReportBranchDto {
  id: number
  code: string
  name: string
}

export interface ReportHeader {
  branch: ReportBranchDto | null
  scope?: 'BRANCH' | 'CHAIN'
  from: string
  to: string
  generatedAt: string
}

export interface PackageReportRow {
  packageId: number
  packageCode: string
  packageName: string
  packageType: ReportPackageType
  quantity: number
  grossAmount: number
  discountAmount: number
  revenue: number
}

export interface RevenueTotals {
  packageRevenue: number
  productRevenue: number
  transferFeeRevenue: number
  total: number
}

export interface PackageReportDto extends ReportHeader {
  rows: PackageReportRow[]
  totals: RevenueTotals
}

export interface TrainerReportRow {
  trainerId: number
  staffCode: string
  fullName: string
  ptDone: number
  ptNoShow: number
  ptUnconfirmed: number
  commission: number
  classSessions: number
  classAttendances: number
}

export interface TrainerReportDto extends ReportHeader {
  rows: TrainerReportRow[]
}

export interface ClassReportRow {
  classTypeId: number
  classTypeName: string
  sessions: number
  cancelledSessions: number
  capacity: number
  bookings: number
  attended: number
  noShow: number
  fillRate: number | null
  attendanceRate: number | null
}

export interface ClassReportDto extends ReportHeader {
  rows: ClassReportRow[]
}

export interface RetentionRow {
  packageType?: ReportPackageType | null
  expired: number
  renewed: number
  rate: number | null
}

export interface RetentionReportDto extends ReportHeader {
  renewalWindowDays: number
  pendingWindow: boolean
  rows: RetentionRow[]
  total: RetentionRow
}

export interface ReportQuery {
  from: string
  to: string
  branchId?: number
}

export interface ExportResult {
  blob: Blob
  filename: string
}

export interface ReportsGateway {
  packages(query: ReportQuery): Promise<PackageReportDto>
  trainers(query: ReportQuery): Promise<TrainerReportDto>
  classes(query: ReportQuery): Promise<ClassReportDto>
  retention(query: ReportQuery): Promise<RetentionReportDto>
  exportReport(type: ReportType, format: ExportFormat, query: ReportQuery): Promise<ExportResult>
}
