import { Alert, Button, Card, Skeleton } from 'antd'
import { useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import '../../../components/feature-pages.css'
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
  const [initial] = useState(() => resolveAuditDates())
  const [selected, setSelected] = useState<number>()
  const initialQuery: AuditLogQuery = { ...initial, page: 0, size: pageSize }
  const logs = useRemoteQuery(auditLogsApi.list, initialQuery)

  return (
    <section className="feature-page audit-log-page" aria-labelledby="audit-log-heading">
      <header className="feature-heading">
        <h2 id="audit-log-heading">Nhật ký hoạt động</h2>
      </header>
      <Card className="audit-log-filter-card">
        <AuditLogFilters
          initial={initial}
          showBranch={user?.role === 'SUPER_ADMIN'}
          onApply={(filter) => logs.changeQuery({ ...filter, page: 0, size: pageSize })}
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
