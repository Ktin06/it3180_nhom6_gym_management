import { Alert, Button, Form, Input, Modal, Tag, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import {
  extractFieldErrors,
  formatSignedQuantity,
  parseIntegerInput,
} from '../sales-format'
import type { InventoriesGateway, InventoryRowDto } from '../types/sales'

const MAX_ADJUST_ABS = 100_000
const VALIDATED_FIELDS = ['note'] as const

interface AdjustFormValues {
  actualCount: string
  note: string
}

/**
 * Hộp thoại điều chỉnh kho sau kiểm kê (UC-F12.3, BR-F12-05).
 * Người dùng nhập số đếm thực tế; màn hình tự tính và hiện số chênh lệch trước khi gửi.
 */
export function StockAdjustModal({
  row,
  branchId,
  inventories,
  onClose,
  onSaved,
}: {
  row: InventoryRowDto
  branchId: number | null
  inventories: InventoriesGateway
  onClose: () => void
  onSaved: () => void
}) {
  const [form] = Form.useForm<AdjustFormValues>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string>()
  const watchedCount = Form.useWatch('actualCount', form)
  const parsedCount = parseIntegerInput(watchedCount)
  const computedChange =
    parsedCount !== null && parsedCount >= 0 ? parsedCount - row.quantity : null

  async function submit(values: AdjustFormValues) {
    const actualCount = parseIntegerInput(values.actualCount)
    if (actualCount === null || actualCount < 0) return
    const change = actualCount - row.quantity
    if (change === 0) return

    setSaving(true)
    setError(undefined)
    try {
      await inventories.adjust({
        branchId,
        productId: row.productId,
        change,
        note: values.note.trim(),
      })
      onSaved()
    } catch (cause) {
      setError(errorMessage(cause))
      const fields = extractFieldErrors(cause, VALIDATED_FIELDS)
      if (fields.length > 0) form.setFields(fields)
    } finally {
      setSaving(false)
    }
  }

  return (
    <Modal
      open
      title={`Điều chỉnh kho – ${row.name}`}
      onCancel={saving ? undefined : onClose}
      closable={!saving}
      mask={{ closable: !saving }}
      width={520}
      footer={null}
    >
      <Typography.Paragraph type="secondary" style={{ marginBottom: 16 }}>
        Mã hàng: <strong>{row.sku}</strong> · Tồn hiện tại: <strong>{row.quantity}</strong>
        {row.unit ? ` ${row.unit}` : ''}
      </Typography.Paragraph>
      <Form form={form} layout="vertical" disabled={saving} onFinish={submit}>
        {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
        <Form.Item
          name="actualCount"
          label="Số đếm thực tế"
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập số đếm thực tế.' },
            {
              validator: (_, value: string | undefined) => {
                if (!value?.trim()) return Promise.resolve()
                const actual = parseIntegerInput(value)
                if (actual === null) {
                  return Promise.reject(new Error('Số đếm thực tế phải là số nguyên.'))
                }
                if (actual < 0) {
                  return Promise.reject(new Error('Số đếm thực tế không được âm.'))
                }
                const diff = actual - row.quantity
                if (diff === 0) {
                  return Promise.reject(new Error('Số lượng điều chỉnh phải khác 0.'))
                }
                if (Math.abs(diff) > MAX_ADJUST_ABS) {
                  return Promise.reject(new Error('Số lượng điều chỉnh vượt giới hạn cho phép.'))
                }
                return Promise.resolve()
              },
            },
          ]}
        >
          <Input inputMode="numeric" placeholder={`Nhập số đếm được (hiện tại: ${row.quantity})`} />
        </Form.Item>
        {computedChange !== null && (
          <div style={{ marginBottom: 16 }}>
            <Tag
              color={
                computedChange === 0 ? 'default' : computedChange > 0 ? 'green' : 'volcano'
              }
            >
              Chênh lệch: {formatSignedQuantity(computedChange)}
            </Tag>
          </div>
        )}
        <Form.Item
          name="note"
          label="Lý do điều chỉnh"
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập lý do điều chỉnh.' },
            {
              validator: (_, value: string | undefined) =>
                !value || value.trim().length <= 500
                  ? Promise.resolve()
                  : Promise.reject(new Error('Lý do tối đa 500 ký tự.')),
            },
          ]}
        >
          <Input.TextArea rows={2} placeholder="Ví dụ: Vỡ 2 chai, hoặc Đếm sót lúc kiểm kê" />
        </Form.Item>
        <div className="feature-form-actions">
          <Button disabled={saving} onClick={onClose} style={{ minHeight: 40 }}>
            Hủy
          </Button>
          <Button type="primary" htmlType="submit" loading={saving} style={{ minHeight: 40 }}>
            Lưu điều chỉnh
          </Button>
        </div>
      </Form>
    </Modal>
  )
}
