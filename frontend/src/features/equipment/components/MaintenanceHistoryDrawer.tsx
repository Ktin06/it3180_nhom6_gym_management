import { Drawer, Tag } from 'antd'
import { useCallback } from 'react'
import type { PageQuery } from '../../../services/list-types'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { vndFormat } from '../../invoices/invoice-format'
import { equipmentApi } from '../api/equipment-api'
import { equipmentDate, maintenanceStatus } from '../equipment-format'
import type { Equipment, MaintenanceLog } from '../types/equipment'
import { EquipmentResults, type EquipmentColumn } from './EquipmentResults'

export function MaintenanceHistoryDrawer({
  item,
  canViewCost,
  onClose,
}: {
  item: Equipment
  canViewCost: boolean
  onClose: () => void
}) {
  const id = item.id
  const loadHistory = useCallback((query: PageQuery) => equipmentApi.history(id, query), [id])
  const history = useRemoteQuery(loadHistory, { page: 0, size: 20 })
  const columns: EquipmentColumn<MaintenanceLog>[] = [
    { label: 'Nội dung', render: (row) => <span className="equipment-issue">{row.issue}</span> },
    {
      label: 'Trạng thái',
      render: (row) => (
        <Tag color={maintenanceStatus[row.status].color}>{maintenanceStatus[row.status].label}</Tag>
      ),
    },
    { label: 'Người báo', render: (row) => row.reportedByName ?? '—' },
    { label: 'Ngày báo', render: (row) => equipmentDate(row.reportedDate) },
    { label: 'Ngày hẹn', render: (row) => equipmentDate(row.scheduledDate) },
    { label: 'Ngày hoàn tất', render: (row) => equipmentDate(row.completedDate) },
  ]
  if (canViewCost && history.data?.content.some(({ cost }) => cost !== null)) {
    columns.push({
      label: 'Chi phí',
      render: ({ cost }) => (cost === null ? '—' : vndFormat.format(cost)),
    })
  }

  return (
    <Drawer
      open
      title={`Lịch sử bảo trì · ${item.name}`}
      onClose={onClose}
      size="min(100vw, 820px)"
    >
      <EquipmentResults
        label="Lịch sử bảo trì"
        emptyMessage="Thiết bị chưa có lịch sử bảo trì."
        columns={columns}
        query={history}
        onPage={(page) => history.changeQuery({ ...history.query, page })}
      />
    </Drawer>
  )
}
