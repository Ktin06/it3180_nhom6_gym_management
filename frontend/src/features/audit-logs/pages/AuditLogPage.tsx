import { Alert, Button, Card, Skeleton } from 'antd'
import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import '../../../components/feature-pages.css'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { auditLogsApi } from '../api/audit-logs-api'
import { resolveAuditDates } from '../audit-dates'
import { AuditLogDetailDialog } from '../components/AuditLogDetailDialog'
import { AuditLogFilters } from '../components/AuditLogFilters'
import { AuditLogTable } from '../components/AuditLogTable'
import type { AuditLogQuery } from '../types/audit-logs'
import '../audit-logs.css'

const pageSize = 20

export function AuditLogPage() {
  const { user } = useAuth()
  const { branchId } = useSelectedBranch()
  const scopeBranchId = user?.role === 'SUPER_ADMIN' ? (branchId ?? undefined) : undefined
  const [initial] = useState(() => resolveAuditDates())
  const [selected, setSelected] = useState<number>()
  const initialQuery: AuditLogQuery = {
    ...initial,
    branchId: scopeBranchId,
    page: 0,
    size: pageSize,
  }
  const logs = useRemoteQuery(auditLogsApi.list, initialQuery)
  const prevBranchRef = useRef(scopeBranchId)

  useEffect(() => {
    if (prevBranchRef.current === scopeBranchId) return
    prevBranchRef.current = scopeBranchId
    logs.changeQuery({ ...logs.query, branchId: scopeBranchId, page: 0 })
  }, [scopeBranchId, logs])

  return (
    <section className="feature-page audit-log-page" aria-labelledby="audit-log-heading">
      <header className="feature-heading">
        <h2 id="audit-log-heading">Nhật ký hoạt động</h2>
      </header>
      <Card className="audit-log-filter-card">
        <AuditLogFilters
          initial={initial}
          onApply={(filter) =>
            logs.changeQuery({ ...filter, branchId: scopeBranchId, page: 0, size: pageSize })
          }
        />
      </Card>
      <Card className="audit-log-results">
        {logs.loading && (
          <div role="status" aria-label="Đang tải nhật ký">
            <Skeleton active />
          </div>
        )}
        {Boolean(logs.error) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(logs.error)}
            action={
              <Button size="small" onClick={logs.reload}>
                Thử lại
              </Button>
            }
          />
        )}
        {logs.data && (
          <AuditLogTable
            data={logs.data}
            onPageChange={(page) => logs.changeQuery({ ...logs.query, page })}
            onView={setSelected}
          />
        )}
      </Card>
      {selected !== undefined && (
        <AuditLogDetailDialog key={selected} id={selected} onClose={() => setSelected(undefined)} />
      )}
    </section>
  )
}
