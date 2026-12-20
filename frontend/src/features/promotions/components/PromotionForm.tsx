import { Alert, Button, Input } from 'antd'
import { useState, type FormEvent } from 'react'
import type { DashboardBranch } from '../../dashboard/types/dashboard'
import { promotionInputTime, promotionRequestTime } from '../promotion-format'
import type {
  CreatePromotionInput,
  Promotion,
  PromotionType,
  UpdatePromotionInput,
} from '../types/promotion'

type PromotionFormProps = {
  saving: boolean
  onCancel: () => void
} & (
  | {
      mode: 'create'
      branches?: DashboardBranch[]
      onSave: (input: CreatePromotionInput) => Promise<void>
    }
  | {
      mode: 'edit'
      promotion: Promotion
      conflict: boolean
      onSave: (input: UpdatePromotionInput) => Promise<void>
    }
)

const integerMax = 2_147_483_647

function readInteger(data: FormData, name: string, label: string): number | null {
  const text = String(data.get(name) ?? '')
  if (!text) return null
  const value = Number(text)
  if (!Number.isInteger(value) || value < 0 || value > integerMax) {
    throw new Error(`${label} phải là số nguyên từ 0 đến 2.147.483.647.`)
  }
  return value
}

export function PromotionForm(props: PromotionFormProps) {
  const { saving, onCancel } = props
  const initial = props.mode === 'edit' ? props.promotion : undefined
  const locked = (initial?.usedCount ?? 0) > 0
  const conflict = props.mode === 'edit' && props.conflict
  const [type, setType] = useState<PromotionType>(initial?.type ?? 'PERCENT')
  const [error, setError] = useState<string>()

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (saving || conflict) return
    setError(undefined)
    const form = new FormData(event.currentTarget)
    try {
      const startAt = promotionRequestTime(String(form.get('startAt') ?? ''), initial?.startAt)
      const endAt = promotionRequestTime(String(form.get('endAt') ?? ''), initial?.endAt)
      if (!startAt || !endAt) throw new Error('Nhập thời điểm bắt đầu và kết thúc hợp lệ.')
      const changedTimes = startAt !== initial?.startAt || endAt !== initial?.endAt
      if (changedTimes && Date.parse(endAt) <= Date.parse(startAt)) {
        throw new Error('Thời điểm kết thúc phải sau thời điểm bắt đầu.')
      }
      const value = locked ? initial?.value : readInteger(form, 'value', 'Mức giảm')
      if (value == null) throw new Error('Nhập mức giảm.')
      const fields = {
        type,
        value,
        maxDiscount: locked
          ? (initial?.maxDiscount ?? null)
          : type === 'PERCENT'
            ? readInteger(form, 'maxDiscount', 'Mức giảm tối đa')
            : null,
        minAmount: locked
          ? (initial?.minAmount ?? null)
          : readInteger(form, 'minAmount', 'Giá trị hóa đơn tối thiểu'),
        startAt,
        endAt,
        usageLimit: readInteger(form, 'usageLimit', 'Số lượt tối đa'),
      }
      if (props.mode === 'edit') {
        void props.onSave({ ...fields, version: props.promotion.version })
        return
      }
      const code = String(form.get('code') ?? '')
        .trim()
        .toUpperCase()
      if (!/^[A-Z0-9-]{3,50}$/.test(code)) {
        throw new Error(
          'Mã giảm giá phải có 3–50 ký tự, chỉ gồm chữ cái A–Z, chữ số hoặc dấu gạch ngang.',
        )
      }
      const branchId = props.branches ? { branchId: Number(form.get('branchId')) || null } : {}
      void props.onSave({ ...fields, code, ...branchId })
    } catch (cause) {
      if (cause instanceof Error) setError(cause.message)
    }
  }

  return (
    <form className="promotions-editor" noValidate onSubmit={submit}>
      {error && <Alert type="error" title={error} showIcon />}
      <fieldset className="promotions-fields" disabled={saving || conflict}>
        <label>
          Mã giảm giá
          <Input name="code" defaultValue={initial?.code} readOnly={Boolean(initial)} required />
        </label>
        {props.mode === 'create' && props.branches && (
          <label>
            Chi nhánh
            <select name="branchId" aria-label="Chi nhánh">
              <option value="">Toàn chuỗi</option>
              {props.branches.filter((branch) => branch.status === 'ACTIVE').map((branch) => (
                <option key={branch.id} value={branch.id}>
                  {branch.name} ({branch.code})
                </option>
              ))}
            </select>
          </label>
        )}
        <label>
          Loại giảm
          <select
            aria-label="Loại giảm"
            value={type}
            disabled={locked}
            onChange={(event) => setType(event.target.value as PromotionType)}
          >
            <option value="PERCENT">Phần trăm</option>
            <option value="FIXED">Số tiền cố định</option>
          </select>
        </label>
        <label>
          {type === 'PERCENT' ? 'Mức giảm (%)' : 'Mức giảm (đ)'}
          <Input
            name="value"
            type="number"
            step={1}
            min={0}
            inputMode="numeric"
            defaultValue={initial?.value}
            disabled={locked}
            required
          />
        </label>
        {type === 'PERCENT' && (
          <label>
            Mức giảm tối đa (đ)
            <Input
              name="maxDiscount"
              type="number"
              step={1}
              min={0}
              inputMode="numeric"
              defaultValue={initial?.maxDiscount ?? undefined}
              disabled={locked}
            />
          </label>
        )}
        <label>
          Giá trị hóa đơn tối thiểu (đ)
          <Input
            name="minAmount"
            type="number"
            step={1}
            min={0}
            inputMode="numeric"
            defaultValue={initial?.minAmount ?? undefined}
            disabled={locked}
          />
        </label>
        <label>
          Bắt đầu
          <Input
            name="startAt"
            type="datetime-local"
            step={1}
            defaultValue={initial && promotionInputTime(initial.startAt)}
            required
          />
        </label>
        <label>
          Kết thúc
          <Input
            name="endAt"
            type="datetime-local"
            step={1}
            defaultValue={initial && promotionInputTime(initial.endAt)}
            required
          />
        </label>
        <label>
          Số lượt tối đa
          <Input
            name="usageLimit"
            type="number"
            step={1}
            min={0}
            inputMode="numeric"
            defaultValue={initial?.usageLimit ?? undefined}
            placeholder="Không giới hạn"
          />
        </label>
      </fieldset>
      <p className="promotions-form-note">Thời gian theo giờ Việt Nam (UTC+7).</p>
      {locked && (
        <p className="promotions-form-note">
          Mã đã có lượt dùng. Có thể đổi thời gian và giới hạn lượt.
        </p>
      )}
      <div className="promotions-actions">
        <Button onClick={onCancel} disabled={saving}>
          Hủy
        </Button>
        <Button htmlType="submit" type="primary" loading={saving} disabled={saving || conflict}>
          Lưu mã
        </Button>
      </div>
    </form>
  )
}
