import { Alert, Button, Input, Modal, Select, Typography } from 'antd'
import { useState, type FormEvent } from 'react'
import { BADGE_ICONS, isIconKey, RULE_TYPE_LABELS } from '../badge-meta'
import '../gamification.css'
import type { Badge, BadgeInput, RuleType } from '../types/gamification'

/** Giá trị các ô đúng như đang hiện: mốc là chuỗi đã gõ, biểu tượng rỗng là mặc định. */
interface Fields {
  code: string
  name: string
  description: string
  icon: string
  ruleType?: RuleType
  threshold: string
}

const fieldsOf = (badge: Badge | undefined): Fields => ({
  code: badge?.code ?? '',
  name: badge?.name ?? '',
  description: badge?.description ?? '',
  icon: badge && isIconKey(badge.icon) ? badge.icon : '',
  ruleType: badge?.ruleType,
  threshold: badge ? String(badge.threshold) : '',
})

function toInput(fields: Fields): BadgeInput | string {
  const { code, name, description, icon, ruleType, threshold } = fields
  if (!/^[A-Z0-9_]{3,50}$/.test(code))
    return 'Mã huy hiệu chỉ gồm chữ in hoa, số, dấu gạch dưới và dài từ 3 đến 50 ký tự.'
  if (!name.trim()) return 'Tên huy hiệu không được để trống.'
  if (name.length > 100) return 'Tên huy hiệu tối đa 100 ký tự.'
  if (description.length > 500) return 'Mô tả huy hiệu tối đa 500 ký tự.'
  if (!ruleType) return 'Chọn loại điều kiện.'
  if (!/^\d+$/.test(threshold) || Number(threshold) < 1 || Number(threshold) > 365)
    return 'Mốc của huy hiệu phải từ 1 đến 365 ngày.'
  return {
    code,
    name,
    description: description || null,
    icon: icon || null,
    ruleType,
    threshold: Number(threshold),
  }
}

export function BadgeFormModal({
  badge,
  saving,
  blocked,
  serverError,
  onSubmit,
  onClose,
}: {
  /** Bản mới nhất của huy hiệu đang sửa; không có thì là thêm mới. */
  badge?: Badge
  saving: boolean
  blocked: boolean
  serverError?: string
  onSubmit: (input: BadgeInput) => void
  onClose: () => void
}) {
  // Ô chưa sửa theo bản mới nhất của huy hiệu; ô đã sửa giữ đúng điều đã gõ.
  const [edits, setEdits] = useState<Partial<Fields>>({})
  const [error, setError] = useState('')
  const latest = fieldsOf(badge)
  const earned = (badge?.earnedCount ?? 0) > 0
  // Đã có người đạt thì loại và mốc luôn là của máy chủ, kể cả khi người dùng gõ trước lúc biết điều đó.
  const fields: Fields = {
    ...latest,
    ...edits,
    ...(earned && { ruleType: latest.ruleType, threshold: latest.threshold }),
  }
  const set = (change: Partial<Fields>) => {
    if (!saving) setEdits((previous) => ({ ...previous, ...change }))
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    const input = toInput(fields)
    if (typeof input === 'string') {
      setError(input)
      return
    }
    setError('')
    onSubmit(input)
  }

  const shownError = error || serverError
  return (
    <Modal open title={badge ? 'Sửa huy hiệu' : 'Thêm huy hiệu'} footer={null} onCancel={onClose}>
      <form className="gamification-form" onSubmit={submit} noValidate>
        <label>
          Mã huy hiệu
          <Input
            size="large"
            disabled={saving || badge !== undefined}
            value={fields.code}
            onChange={(e) => set({ code: e.target.value })}
          />
        </label>
        <label>
          Tên huy hiệu
          <Input
            size="large"
            disabled={saving}
            value={fields.name}
            onChange={(e) => set({ name: e.target.value })}
          />
        </label>
        <label>
          Mô tả (có thể bỏ trống)
          <Input.TextArea
            rows={2}
            disabled={saving}
            value={fields.description}
            onChange={(e) => set({ description: e.target.value })}
          />
        </label>
        <div>
          <label htmlFor="badge-icon">Biểu tượng</label>
          <Select
            id="badge-icon"
            size="large"
            style={{ width: '100%' }}
            disabled={saving}
            value={fields.icon}
            onChange={(icon: string) => set({ icon })}
            options={[
              { value: '', label: 'Mặc định' },
              ...Object.entries(BADGE_ICONS).map(([value, { label }]) => ({ value, label })),
            ]}
          />
        </div>
        <div>
          <label htmlFor="badge-rule">Loại điều kiện</label>
          <Select
            id="badge-rule"
            size="large"
            style={{ width: '100%' }}
            disabled={saving || earned}
            value={fields.ruleType}
            onChange={(ruleType: RuleType) => set({ ruleType })}
            options={Object.entries(RULE_TYPE_LABELS).map(([value, label]) => ({ value, label }))}
          />
        </div>
        <label>
          Mốc (ngày)
          <Input
            inputMode="numeric"
            size="large"
            disabled={saving || earned}
            value={fields.threshold}
            onChange={(e) => set({ threshold: e.target.value })}
          />
        </label>
        {earned && (
          <Typography.Text type="secondary">
            Đã có hội viên đạt, không đổi được điều kiện. Hãy ngừng dùng và tạo huy hiệu mới.
          </Typography.Text>
        )}
        {shownError && <Alert type="error" title={shownError} />}
        <Button type="primary" htmlType="submit" loading={saving} disabled={blocked && !saving}>
          Lưu huy hiệu
        </Button>
        <Button onClick={onClose}>Quay lại</Button>
      </form>
    </Modal>
  )
}
