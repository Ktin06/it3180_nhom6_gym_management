import { http } from '../../../services/http'
import { decodePdfProblem } from '../../invoices/invoice-errors'
import { REPORT_TYPE_SLUG } from '../reports-format'
import type {
  ClassReportDto,
  ExportFormat,
  ExportResult,
  PackageReportDto,
  ReportQuery,
  ReportsGateway,
  ReportType,
  RetentionReportDto,
  TrainerReportDto,
} from '../types/reports'

function buildQueryParams(query: ReportQuery): Record<string, string | number> {
  const params: Record<string, string | number> = {
    from: query.from,
    to: query.to,
  }
  if (query.branchId !== undefined) params.branchId = query.branchId
  return params
}

function parseFilename(
  headerValue: unknown,
  fallbackName: string,
): string {
  if (typeof headerValue !== 'string' || !headerValue) return fallbackName
  const utf8Match = /filename\*=UTF-8''([^;]+)/i.exec(headerValue)
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1].trim())
    } catch {
      return utf8Match[1].trim()
    }
  }
  const quotedMatch = /filename="([^"]+)"/i.exec(headerValue)
  if (quotedMatch?.[1]) return quotedMatch[1]
  const plainMatch = /filename=([^;]+)/i.exec(headerValue)
  return plainMatch?.[1]?.trim() || fallbackName
}

export function triggerBlobDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

export const liveReportsApi: ReportsGateway = {
  packages: async (query) =>
    (await http.get<PackageReportDto>('/reports/packages', { params: buildQueryParams(query) }))
      .data,
  trainers: async (query) =>
    (await http.get<TrainerReportDto>('/reports/trainers', { params: buildQueryParams(query) }))
      .data,
  classes: async (query) =>
    (await http.get<ClassReportDto>('/reports/classes', { params: buildQueryParams(query) })).data,
  retention: async (query) =>
    (await http.get<RetentionReportDto>('/reports/retention', { params: buildQueryParams(query) }))
      .data,
  exportReport: async (
    type: ReportType,
    format: ExportFormat,
    query: ReportQuery,
  ): Promise<ExportResult> => {
    try {
      const response = await http.get<Blob>(`/reports/${type}/export`, {
        params: { format, ...buildQueryParams(query) },
        responseType: 'blob',
      })
      const fallback = `bao-cao-${REPORT_TYPE_SLUG[type]}-${query.from}-${query.to}.${format}`
      const disposition =
        response.headers?.['content-disposition'] ?? response.headers?.['Content-Disposition']
      return {
        blob: response.data,
        filename: parseFilename(disposition, fallback),
      }
    } catch (error) {
      await decodePdfProblem(error)
      throw error
    }
  },
}

async function gateway(): Promise<ReportsGateway> {
  if (import.meta.env.DEV && import.meta.env.VITE_F16_MOCK === 'true') {
    return (await import('./mock-reports')).mockReportsApi
  }
  return liveReportsApi
}

export const reportsApi: ReportsGateway = {
  packages: async (query) => (await gateway()).packages(query),
  trainers: async (query) => (await gateway()).trainers(query),
  classes: async (query) => (await gateway()).classes(query),
  retention: async (query) => (await gateway()).retention(query),
  exportReport: async (type, format, query) =>
    (await gateway()).exportReport(type, format, query),
}
