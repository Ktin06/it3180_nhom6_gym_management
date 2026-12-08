import { Input } from 'antd'
import { useState } from 'react'
import { equipmentApi } from '../api/equipment-api'
import type { Equipment } from '../types/equipment'
import { EquipmentDialog } from './EquipmentDialog'

export function BreakdownDialog({
  item,
  onClose,
  onSaved,
}: {
  item: Equipment
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const [issue, setIssue] = useState('')
  return (
    <EquipmentDialog
      title={`Báo hỏng · ${item.name}`}
      confirmText="Gửi báo hỏng"
      onClose={onClose}
      onSave={async () => {
        if (!issue.trim()) throw new Error('Mô tả lỗi không được để trống.')
        await equipmentApi.report(item.id, issue.trim())
        onSaved('Đã gửi báo hỏng.')
      }}
    >
      <label>
        Mô tả lỗi
        <Input.TextArea
          value={issue}
          maxLength={1000}
          required
          rows={4}
          onChange={(event) => setIssue(event.target.value)}
        />
      </label>
    </EquipmentDialog>
  )
}
