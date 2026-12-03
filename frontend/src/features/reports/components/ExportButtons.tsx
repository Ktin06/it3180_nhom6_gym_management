import { FileExcelOutlined, FilePdfOutlined } from '@ant-design/icons'
import { Button, Space } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { triggerBlobDownload } from '../api/reports-api'
import type { ExportFormat, ReportQuery, ReportsGateway, ReportType } from '../types/reports'

/** Hai nút xuất Excel / PDF cho tab báo cáo đang xem (UC-F16.5, BR-F16-11). */
export function ExportButtons({
  reportType,
  query,
  disabled = false,
  api,
  onDownload = triggerBlobDownload,
  onError,
}: {
  reportType: ReportType
  query: ReportQuery
  disabled?: boolean
  api: ReportsGateway
  onDownload?: (blob: Blob, filename: string) => void
  onError: (message: string | undefined) => void
}) {
  const [busyFormat, setBusyFormat] = useState<ExportFormat | null>(null)

  async function handleExport(format: ExportFormat) {
    setBusyFormat(format)
    onError(undefined)
    try {
      const { blob, filename } = await api.exportReport(reportType, format, query)
      onDownload(blob, filename)
    } catch (cause) {
      onError(errorMessage(cause))
    } finally {
      setBusyFormat(null)
    }
  }

  return (
    <Space wrap>
      <Button
        icon={<FileExcelOutlined />}
        disabled={disabled || busyFormat !== null}
        loading={busyFormat === 'xlsx'}
        onClick={() => void handleExport('xlsx')}
      >
        Xuất Excel
      </Button>
      <Button
        icon={<FilePdfOutlined />}
        disabled={disabled || busyFormat !== null}
        loading={busyFormat === 'pdf'}
        onClick={() => void handleExport('pdf')}
      >
        Xuất PDF
      </Button>
    </Space>
  )
}
