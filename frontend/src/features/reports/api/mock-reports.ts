import { REPORT_TYPE_SLUG } from '../reports-format'
import type {
  ClassReportDto,
  PackageReportDto,
  ReportHeader,
  ReportsGateway,
  RetentionReportDto,
  TrainerReportDto,
} from '../types/reports'

function makeHeader(branchId: number | undefined, from: string, to: string): ReportHeader {
  const id = branchId ?? 1
  return {
    branch: {
      id,
      code: `CN0${id}`,
      name: id === 2 ? 'Cơ sở 2' : 'Cơ sở 1',
    },
    from,
    to,
    generatedAt: '2026-12-02T03:15:00Z',
  }
}

export function createMockReportsApi(): ReportsGateway {
  return {
    async packages(query): Promise<PackageReportDto> {
      const header = makeHeader(query.branchId, query.from, query.to)
      const scale = query.branchId === 2 ? 2 : 1
      return {
        ...header,
        rows: [
          {
            packageId: 7,
            packageCode: 'PT10',
            packageName: 'PT 10 buổi',
            packageType: 'PT',
            quantity: 1 * scale,
            grossAmount: 3000000 * scale,
            discountAmount: 0,
            revenue: 3000000 * scale,
          },
          {
            packageId: 1,
            packageCode: 'GYM1M',
            packageName: 'Gym 1 tháng',
            packageType: 'TIME',
            quantity: 2 * scale,
            grossAmount: 1000000 * scale,
            discountAmount: 50000 * scale,
            revenue: 950000 * scale,
          },
        ],
        totals: {
          packageRevenue: 3950000 * scale,
          productRevenue: 60000 * scale,
          transferFeeRevenue: 200000 * scale,
          total: 4210000 * scale,
        },
      }
    },
    async trainers(query): Promise<TrainerReportDto> {
      return {
        ...makeHeader(query.branchId, query.from, query.to),
        rows: [
          {
            trainerId: 4,
            staffCode: 'NV004',
            fullName: 'Trần Văn An',
            ptDone: 5,
            ptNoShow: 1,
            ptUnconfirmed: 1,
            commission: 150000,
            classSessions: 3,
            classAttendances: 20,
          },
          {
            trainerId: 5,
            staffCode: 'NV005',
            fullName: 'Lê Minh Bình',
            ptDone: 0,
            ptNoShow: 0,
            ptUnconfirmed: 0,
            commission: 0,
            classSessions: 0,
            classAttendances: 0,
          },
        ],
      }
    },
    async classes(query): Promise<ClassReportDto> {
      return {
        ...makeHeader(query.branchId, query.from, query.to),
        rows: [
          {
            classTypeId: 2,
            classTypeName: 'Yoga',
            sessions: 4,
            cancelledSessions: 1,
            capacity: 80,
            bookings: 60,
            attended: 45,
            noShow: 5,
            fillRate: 75.0,
            attendanceRate: 90.0,
          },
          {
            classTypeId: 3,
            classTypeName: 'Boxing',
            sessions: 2,
            cancelledSessions: 0,
            capacity: 40,
            bookings: 0,
            attended: 0,
            noShow: 0,
            fillRate: 0.0,
            attendanceRate: null,
          },
        ],
      }
    },
    async retention(query): Promise<RetentionReportDto> {
      return {
        ...makeHeader(query.branchId, query.from, query.to),
        renewalWindowDays: 30,
        pendingWindow: true,
        rows: [
          { packageType: 'TIME', expired: 4, renewed: 3, rate: 75.0 },
          { packageType: 'SESSION', expired: 0, renewed: 0, rate: null },
          { packageType: 'PT', expired: 2, renewed: 1, rate: 50.0 },
        ],
        total: { packageType: null, expired: 6, renewed: 4, rate: 66.7 },
      }
    },
    async exportReport(type, format, query) {
      const code = `CN0${query.branchId ?? 1}`
      return {
        blob: new Blob([`mock-${type}-${format}`]),
        filename: `bao-cao-${REPORT_TYPE_SLUG[type]}-${code}-${query.from}-${query.to}.${format}`,
      }
    },
  }
}

export const mockReportsApi: ReportsGateway = createMockReportsApi()
