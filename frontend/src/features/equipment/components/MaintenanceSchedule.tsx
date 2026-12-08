import { Alert, Button, Card, Input, Tag } from 'antd'
import { useState, type FormEvent } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { vndFormat } from '../../invoices/invoice-format'
import { equipmentApi } from '../api/equipment-api'
import { equipmentDate, maintenanceStatus } from '../equipment-format'
import type { MaintenanceLog, MaintenanceQuery, MaintenanceStatus } from '../types/equipment'
import { EquipmentResults, type EquipmentColumn } from './EquipmentResults'
import { MaintenanceActionDialog, type MaintenanceAction } from './MaintenanceActionDialog'

export function MaintenanceSchedule({
  branchId,
  canManage,
}: {
  branchId?: number
  canManage: boolean
}) {
  const initial: MaintenanceQuery = { branchId, page: 0, size: 20 }
  const query = useRemoteQuery(equipmentApi.maintenance, initial)
  const [status, setStatus] = useState<MaintenanceStatus>()
  const [from, setFrom] = useState('')
  const [to, setTo] = useState('')
  const [dateError, setDateError] = useState(false)
  const [action, setAction] = useState<MaintenanceAction>()
  const [message, setMessage] = useState<string>()

  function filter(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const invalid = Boolean(from && to && from > to)
    setDateError(invalid)
    if (!invalid)
      query.changeQuery({ ...initial, from: from || undefined, to: to || undefined, status })
  }

  const columns: EquipmentColumn<MaintenanceLog>[] = [
    {
      label: 'Thiết bị',
      render: (row) => (
        <>
          <strong>{row.equipmentName}</strong>
          <div>{[row.equipmentCode, row.roomName].filter(Boolean).join(' · ') || '—'}</div>
        </>
      ),
    },
    { label: 'Nội dung', render: (row) => <span className="equipment-issue">{row.issue}</span> },
    {
      label: 'Trạng thái',
      render: (row) => (
        <Tag color={maintenanceStatus[row.status].color}>{maintenanceStatus[row.status].label}</Tag>
      ),
    },
    { label: 'Người báo', render: (row) => row.reportedByName ?? '—' },
    {
      label: 'Ngày hẹn',
      render: (row) => (row.scheduledDate ? equipmentDate(row.scheduledDate) : 'Chưa hẹn ngày'),
    },
    { label: 'Ngày hoàn tất', render: (row) => equipmentDate(row.completedDate) },
  ]
  if (canManage && query.data?.content.some(({ cost }) => cost !== null)) {
    columns.push({
      label: 'Chi phí',
      render: ({ cost }) => (cost === null ? '—' : vndFormat.format(cost)),
    })
  }
  if (canManage && query.data?.content.some((row) => row.status !== 'DONE')) {
    columns.push({
      label: 'Thao tác',
      render: (log) =>
        log.status === 'DONE' ? (
          '—'
        ) : (
          <div className="equipment-actions">
            {log.status !== 'IN_PROGRESS' && (
              <>
                <Button onClick={() => setAction({ kind: 'schedule', log })}>
                  {log.status === 'SCHEDULED' ? 'Dời ngày' : 'Hẹn ngày'}
                </Button>
                <Button onClick={() => setAction({ kind: 'start', log })}>Bắt đầu sửa</Button>
              </>
            )}
            <Button type="primary" onClick={() => setAction({ kind: 'complete', log })}>
              Hoàn tất
            </Button>
          </div>
        ),
    })
  }

  return (
    <Card className="equipment-panel">
      <form className="equipment-filters" aria-label="Bộ lọc lịch bảo trì" onSubmit={filter}>
        <label>
          Trạng thái phiếu
          <select
            value={status ?? ''}
            onChange={(event) =>
              setStatus((event.target.value || undefined) as MaintenanceStatus | undefined)
            }
          >
            <option value="">Phiếu đang mở</option>
            {Object.entries(maintenanceStatus).map(([value, { label }]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <label>
          Ngày hẹn từ
          <Input type="date" value={from} onChange={(event) => setFrom(event.target.value)} />
        </label>
        <label>
          Ngày hẹn đến
          <Input type="date" value={to} onChange={(event) => setTo(event.target.value)} />
        </label>
        <Button htmlType="submit">Lọc lịch bảo trì</Button>
      </form>
      {dateError && (
        <Alert
          className="equipment-notice"
          type="error"
          title="Ngày kết thúc không được trước ngày bắt đầu."
        />
      )}
      {message && <Alert className="equipment-notice" type="success" showIcon title={message} />}
      <EquipmentResults
        label="Lịch bảo trì"
        emptyMessage="Không có phiếu bảo trì phù hợp."
        columns={columns}
        query={query}
        onPage={(page) => query.changeQuery({ ...query.query, page })}
      />
      {action && (
        <MaintenanceActionDialog
          action={action}
          onClose={() => setAction(undefined)}
          onSaved={(message) => {
            setAction(undefined)
            setMessage(message)
            query.reload()
          }}
        />
      )}
    </Card>
  )
}
