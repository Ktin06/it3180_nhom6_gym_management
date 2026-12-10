import { Input } from 'antd'
import { useState } from 'react'
import { vnDateIso } from '../../trainer/trainer-time'
import { equipmentApi } from '../api/equipment-api'
import type { Equipment, MaintenanceLog } from '../types/equipment'
import { EquipmentDialog } from './EquipmentDialog'

export type MaintenanceAction =
  | { kind: 'plan'; item: Equipment }
  | { kind: 'schedule' | 'start' | 'complete'; log: MaintenanceLog }

const actions = {
  plan: { label: 'Tạo lịch bảo trì', success: 'Đã tạo lịch bảo trì.' },
  schedule: { label: 'Hẹn ngày', success: 'Đã lưu ngày hẹn.' },
  start: { label: 'Bắt đầu sửa', success: 'Đã bắt đầu sửa.' },
  complete: { label: 'Hoàn tất', success: 'Đã hoàn tất bảo trì.' },
}

export function MaintenanceActionDialog({
  action,
  onClose,
  onSaved,
}: {
  action: MaintenanceAction
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const today = vnDateIso()
  const [issue, setIssue] = useState('')
  const [cost, setCost] = useState('')
  const [falseAlarm, setFalseAlarm] = useState(false)
  const [date, setDate] = useState(() =>
    action.kind === 'schedule' ? (action.log.scheduledDate ?? today) : today,
  )
  const { label, success } = actions[action.kind]
  const name = action.kind === 'plan' ? action.item.name : action.log.equipmentName
  const completionCost = falseAlarm ? '0' : cost

  async function save() {
    switch (action.kind) {
      case 'plan':
        if (!issue.trim()) throw new Error('Nội dung bảo trì không được để trống.')
        await equipmentApi.plan(action.item.id, issue.trim(), date)
        break
      case 'schedule':
        await equipmentApi.schedule(action.log.id, date)
        break
      case 'start':
        await equipmentApi.start(action.log.id)
        break
      case 'complete':
        await equipmentApi.complete(action.log.id, {
          completedDate: date,
          cost: completionCost === '' ? null : Number(completionCost),
          ...(falseAlarm ? { falseAlarm: true } : {}),
        })
        break
    }
    onSaved(success)
  }

  return (
    <EquipmentDialog
      title={`${label} · ${name}`}
      confirmText={label}
      onClose={onClose}
      onSave={save}
    >
      {action.kind === 'plan' && (
        <label>
          Nội dung bảo trì
          <Input.TextArea
            value={issue}
            rows={4}
            required
            maxLength={1000}
            onChange={(event) => setIssue(event.target.value)}
          />
        </label>
      )}
      {(action.kind === 'plan' || action.kind === 'schedule') && (
        <label>
          Ngày hẹn
          <Input
            type="date"
            value={date}
            min={today}
            required
            onChange={(event) => setDate(event.target.value)}
          />
        </label>
      )}
      {action.kind === 'start' && <p>Thiết bị sẽ chuyển sang trạng thái đang bảo trì.</p>}
      {action.kind === 'complete' && (
        <>
          <label>
            Ngày hoàn tất
            <Input
              type="date"
              value={date}
              min={action.log.reportedDate}
              max={today}
              required
              onChange={(event) => setDate(event.target.value)}
            />
          </label>
          <label className="equipment-checkbox">
            <input
              type="checkbox"
              checked={falseAlarm}
              onChange={(event) => setFalseAlarm(event.target.checked)}
            />
            Báo nhầm
          </label>
          <label>
            Chi phí (đ)
            <Input
              type="number"
              min={0}
              max={2147483647}
              step={1}
              value={completionCost}
              disabled={falseAlarm}
              onChange={(event) => setCost(event.target.value)}
            />
          </label>
        </>
      )}
    </EquipmentDialog>
  )
}
