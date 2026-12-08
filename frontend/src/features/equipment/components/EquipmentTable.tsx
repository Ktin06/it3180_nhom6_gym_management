import { Alert, Button, Card, Input, Tag } from 'antd'
import { useState, type FormEvent } from 'react'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { equipmentApi } from '../api/equipment-api'
import { equipmentDate, equipmentStatus, maintenanceStatus } from '../equipment-format'
import type { Equipment, EquipmentQuery, EquipmentStatus } from '../types/equipment'
import { BreakdownDialog } from './BreakdownDialog'
import { EquipmentDialog } from './EquipmentDialog'
import { EquipmentForm } from './EquipmentForm'
import { EquipmentResults, type EquipmentColumn } from './EquipmentResults'
import { MaintenanceActionDialog } from './MaintenanceActionDialog'
import { MaintenanceHistoryDrawer } from './MaintenanceHistoryDrawer'

type EquipmentAction =
  { kind: 'create' } | { kind: 'edit' | 'retire' | 'report' | 'plan' | 'history'; item: Equipment }

export function EquipmentTable({
  branchId,
  branches,
  owner,
  canManage,
}: {
  branchId?: number
  branches: DashboardBranch[]
  owner: boolean
  canManage: boolean
}) {
  const initial: EquipmentQuery = branchId ? { branchId, page: 0, size: 20 } : { page: 0, size: 20 }
  const query = useRemoteQuery(equipmentApi.list, initial)
  const rooms = useRemoteQuery(equipmentApi.rooms, { branchId, includeInactive: true })
  const [q, setQ] = useState('')
  const [roomId, setRoomId] = useState<number>()
  const [status, setStatus] = useState<EquipmentStatus>()
  const [action, setAction] = useState<EquipmentAction>()
  const [message, setMessage] = useState<string>()

  function filter(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    query.changeQuery({ ...initial, q: q.trim() || undefined, roomId, status })
  }

  function saved(message: string) {
    setAction(undefined)
    setMessage(message)
    query.reload()
  }

  const columns: EquipmentColumn<Equipment>[] = [
    {
      label: 'Thiết bị',
      render: (item) => (
        <>
          <strong>{item.name}</strong>
          <div>{item.code ?? '—'}</div>
        </>
      ),
    },
    { label: 'Loại', render: (item) => item.type ?? '—' },
    { label: 'Phòng', render: (item) => item.roomName ?? '—' },
    {
      label: 'Trạng thái',
      render: (item) => (
        <Tag color={equipmentStatus[item.status].color}>{equipmentStatus[item.status].label}</Tag>
      ),
    },
    { label: 'Ngày mua', render: (item) => equipmentDate(item.purchasedAt) },
    {
      label: 'Phiếu đang mở',
      render: ({ openLog }) =>
        openLog ? (
          <>
            {maintenanceStatus[openLog.status].label}
            <div>
              {openLog.scheduledDate ? equipmentDate(openLog.scheduledDate) : 'Chưa hẹn ngày'}
            </div>
          </>
        ) : (
          '—'
        ),
    },
    {
      label: 'Thao tác',
      render: (item) => (
        <div className="equipment-actions">
          {item.status === 'GOOD' && (
            <Button onClick={() => setAction({ kind: 'report', item })}>Báo hỏng</Button>
          )}
          <Button onClick={() => setAction({ kind: 'history', item })}>Lịch sử bảo trì</Button>
          {canManage && item.status !== 'RETIRED' && (
            <>
              <Button onClick={() => setAction({ kind: 'edit', item })}>Sửa</Button>
              {!item.openLog && (
                <Button onClick={() => setAction({ kind: 'plan', item })}>Tạo lịch bảo trì</Button>
              )}
              <Button
                danger
                disabled={Boolean(item.openLog)}
                title={item.openLog ? 'Cần hoàn tất phiếu bảo trì trước khi thanh lý.' : undefined}
                onClick={() => setAction({ kind: 'retire', item })}
              >
                Thanh lý
              </Button>
            </>
          )}
        </div>
      ),
    },
  ]
  if (owner)
    columns.splice(2, 0, {
      label: 'Chi nhánh',
      render: (item) =>
        branches.find((branch) => branch.id === item.branchId)?.name ?? `#${item.branchId}`,
    })

  return (
    <Card className="equipment-panel">
      <form className="equipment-filters" onSubmit={filter} aria-label="Bộ lọc thiết bị">
        <label>
          Tìm thiết bị
          <Input
            value={q}
            maxLength={100}
            placeholder="Tên hoặc mã tài sản"
            onChange={(event) => setQ(event.target.value)}
          />
        </label>
        <label>
          Phòng
          <select
            value={roomId ?? ''}
            disabled={rooms.loading || Boolean(rooms.error)}
            onChange={(event) => setRoomId(Number(event.target.value) || undefined)}
          >
            <option value="">Tất cả phòng</option>
            {rooms.data?.map((room) => (
              <option key={room.id} value={room.id}>
                {room.name}
                {owner && !branchId
                  ? ` · ${branches.find((branch) => branch.id === room.branchId)?.name ?? `#${room.branchId}`}`
                  : ''}
              </option>
            ))}
          </select>
        </label>
        <label>
          Trạng thái thiết bị
          <select
            value={status ?? ''}
            onChange={(event) =>
              setStatus((event.target.value || undefined) as EquipmentStatus | undefined)
            }
          >
            <option value="">Chưa thanh lý</option>
            {Object.entries(equipmentStatus).map(([value, { label }]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <Button htmlType="submit">Lọc thiết bị</Button>
        {canManage && (
          <Button
            type="primary"
            onClick={() => {
              setMessage(undefined)
              setAction({ kind: 'create' })
            }}
          >
            Thêm thiết bị
          </Button>
        )}
      </form>
      {Boolean(rooms.error) && (
        <Alert
          className="equipment-notice"
          type="warning"
          title={errorMessage(rooms.error)}
          action={
            <Button size="small" onClick={rooms.reload}>
              Tải lại phòng
            </Button>
          }
        />
      )}
      {message && <Alert className="equipment-notice" type="success" showIcon title={message} />}
      <EquipmentResults
        label="Danh sách thiết bị"
        emptyMessage="Không có thiết bị phù hợp."
        columns={columns}
        query={query}
        onPage={(page) => query.changeQuery({ ...query.query, page })}
      />
      {(action?.kind === 'create' || action?.kind === 'edit') && (
        <EquipmentForm
          item={action.kind === 'edit' ? action.item : undefined}
          owner={owner}
          branches={branches}
          selectedBranch={branchId}
          onClose={() => setAction(undefined)}
          onSaved={saved}
        />
      )}
      {action?.kind === 'report' && (
        <BreakdownDialog item={action.item} onClose={() => setAction(undefined)} onSaved={saved} />
      )}
      {action?.kind === 'plan' && (
        <MaintenanceActionDialog
          action={{ kind: 'plan', item: action.item }}
          onClose={() => setAction(undefined)}
          onSaved={saved}
        />
      )}
      {action?.kind === 'history' && (
        <MaintenanceHistoryDrawer
          item={action.item}
          canViewCost={canManage}
          onClose={() => setAction(undefined)}
        />
      )}
      {action?.kind === 'retire' && (
        <EquipmentDialog
          title={`Thanh lý · ${action.item.name}`}
          confirmText="Xác nhận thanh lý"
          danger
          onClose={() => setAction(undefined)}
          onSave={async () => {
            await equipmentApi.retire(action.item.id)
            saved('Đã thanh lý thiết bị.')
          }}
        >
          <p>Thiết bị sẽ được lưu trong danh sách đã thanh lý và không thể đưa vào sử dụng lại.</p>
        </EquipmentDialog>
      )}
    </Card>
  )
}
