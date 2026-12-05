import { ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Input, Select } from 'antd'
import { useState } from 'react'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { validateReportPeriod } from '../reports-format'

function branchLabel(branch: DashboardBranch): string {
  const base = `${branch.name} (${branch.code})`
  return branch.status === 'INACTIVE' ? `${base} – Ngừng hoạt động` : base
}

/** Bộ lọc kỳ (mặc định từ ngày 1 tháng này đến hôm nay) và chi nhánh cho chủ chuỗi (UC-F16.1–5). */
export function ReportFilter({
  from,
  to,
  todayVn,
  isChainOwner,
  branches,
  branchId,
  loadingBranches,
  onBranchChange,
  onApply,
  onReload,
}: {
  from: string
  to: string
  todayVn: string
  isChainOwner: boolean
  branches: DashboardBranch[]
  branchId?: number
  loadingBranches: boolean
  onBranchChange: (branchId: number) => void
  onApply: (from: string, to: string) => void
  onReload: () => void
}) {
  const [fromInput, setFromInput] = useState(from)
  const [toInput, setToInput] = useState(to)
  const [validationError, setValidationError] = useState<string>()

  function handleApply() {
    const err = validateReportPeriod(fromInput, toInput, todayVn)
    if (err) {
      setValidationError(err)
      return
    }
    setValidationError(undefined)
    onApply(fromInput, toInput)
  }

  return (
    <div>
      <div className="feature-filters">
        {isChainOwner && (
          <div className="feature-filter">
            <label htmlFor="report-branch">Chi nhánh</label>
            <Select<number>
              id="report-branch"
              loading={loadingBranches}
              value={branchId}
              placeholder="Chọn chi nhánh"
              options={branches.map((branch) => ({
                value: branch.id,
                label: branchLabel(branch),
              }))}
              onChange={onBranchChange}
            />
          </div>
        )}
        <div className="feature-filter">
          <label htmlFor="report-from-date">Từ ngày</label>
          <Input
            id="report-from-date"
            type="date"
            max={todayVn}
            value={fromInput}
            onChange={(e) => setFromInput(e.target.value)}
          />
        </div>
        <div className="feature-filter">
          <label htmlFor="report-to-date">Đến ngày</label>
          <Input
            id="report-to-date"
            type="date"
            max={todayVn}
            value={toInput}
            onChange={(e) => setToInput(e.target.value)}
          />
        </div>
        <Button type="primary" onClick={handleApply}>
          Áp dụng
        </Button>
        <Button icon={<ReloadOutlined />} onClick={onReload}>
          Tải lại
        </Button>
      </div>
      {validationError && (
        <Alert type="warning" showIcon title={validationError} style={{ marginBottom: 16 }} />
      )}
    </div>
  )
}
