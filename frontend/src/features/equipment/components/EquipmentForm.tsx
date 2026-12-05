import { Alert, Button, Input } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { vnDateIso } from '../../trainer/trainer-time'
import { equipmentApi } from '../api/equipment-api'
import type { Equipment } from '../types/equipment'
import { EquipmentDialog } from './EquipmentDialog'

export function EquipmentForm({
  item,
  owner,
  branches,
  selectedBranch,
  onClose,
  onSaved,
}: {
  item?: Equipment
  owner: boolean
  branches: DashboardBranch[]
  selectedBranch?: number
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const activeBranches = branches.filter((branch) => branch.status === 'ACTIVE')
  const defaultBranch = activeBranches.find((branch) => branch.id === selectedBranch)?.id
  const [branchId, setBranchId] = useState(item?.branchId ?? defaultBranch)
  const [roomId, setRoomId] = useState(item?.roomId ?? null)
  const [name, setName] = useState(item?.name ?? '')
  const [code, setCode] = useState(item?.code ?? '')
  const [type, setType] = useState(item?.type ?? '')
  const [purchasedAt, setPurchasedAt] = useState(item?.purchasedAt ?? '')
  const rooms = useRemoteQuery(equipmentApi.rooms, { branchId: owner ? branchId : undefined })
  const roomOptions = rooms.data?.filter((room) => room.status === 'ACTIVE') ?? []

  async function save() {
    if (!name.trim()) throw new Error('Tên thiết bị không được để trống.')
    if (purchasedAt > vnDateIso()) throw new Error('Ngày mua không được sau hôm nay.')
    const input = {
      name: name.trim(),
      code: code.trim() || null,
      type: type.trim() || null,
      roomId,
      purchasedAt: purchasedAt || null,
    }
    if (item) {
      await equipmentApi.update(item.id, input)
      onSaved('Đã cập nhật thiết bị.')
    } else {
      if (owner && !branchId) throw new Error('Vui lòng chọn chi nhánh.')
      await equipmentApi.create(owner ? { ...input, branchId } : input)
      onSaved('Đã thêm thiết bị.')
    }
  }

  return (
    <EquipmentDialog
      title={item ? 'Sửa thiết bị' : 'Thêm thiết bị'}
      confirmText="Lưu thiết bị"
      onClose={onClose}
      onSave={save}
    >
      <label>
        Tên thiết bị
        <Input
          value={name}
          maxLength={255}
          required
          onChange={(event) => setName(event.target.value)}
        />
      </label>
      <label>
        Mã tài sản
        <Input value={code} maxLength={50} onChange={(event) => setCode(event.target.value)} />
      </label>
      <label>
        Loại thiết bị
        <Input value={type} maxLength={50} onChange={(event) => setType(event.target.value)} />
      </label>
      {owner && !item && (
        <label>
          Chi nhánh
          <select
            value={branchId ?? ''}
            required
            onChange={(event) => {
              const next = Number(event.target.value) || undefined
              setBranchId(next)
              setRoomId(null)
              rooms.changeQuery({ branchId: next })
            }}
          >
            <option value="">Chọn chi nhánh</option>
            {activeBranches.map((branch) => (
              <option key={branch.id} value={branch.id}>
                {branch.name}
              </option>
            ))}
          </select>
        </label>
      )}
      <label>
        Phòng
        <select
          value={roomId ?? ''}
          disabled={(owner && !branchId) || rooms.loading || Boolean(rooms.error)}
          onChange={(event) => setRoomId(Number(event.target.value) || null)}
        >
          <option value="">Không gắn phòng</option>
          {item?.roomId && !roomOptions.some((room) => room.id === item.roomId) && (
            <option value={item.roomId}>
              {item.roomName ?? `Phòng #${item.roomId}`} (phòng hiện tại)
            </option>
          )}
          {roomOptions.map((room) => (
            <option key={room.id} value={room.id}>
              {room.name}
            </option>
          ))}
        </select>
      </label>
      {Boolean(rooms.error) && (
        <Alert
          type="warning"
          title={errorMessage(rooms.error)}
          action={
            <Button size="small" onClick={rooms.reload}>
              Tải lại phòng
            </Button>
          }
        />
      )}
      <label>
        Ngày mua
        <Input
          type="date"
          max={vnDateIso()}
          value={purchasedAt}
          onChange={(event) => setPurchasedAt(event.target.value)}
        />
      </label>
    </EquipmentDialog>
  )
}
