import { Alert, Button, Form, Input, Modal, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import {
  extractFieldErrors,
  integerRangeRule,
  MAX_JAVA_INT,
  parseIntegerInput,
} from '../sales-format'
import type { InventoriesGateway, InventoryRowDto } from '../types/sales'

const MAX_IMPORT_QTY = 100_000
const VALIDATED_FIELDS = ['quantity', 'unitCost', 'note'] as const

interface ImportFormValues {
  quantity: string
  unitCost?: string
  note?: string
}

/** Hộp thoại nhập hàng cho một sản phẩm tại chi nhánh (UC-F12.2). */
export function StockImportModal({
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
  const [form] = Form.useForm<ImportFormValues>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string>()

  async function submit(values: ImportFormValues) {
    setSaving(true)
    setError(undefined)
    const quantity = parseIntegerInput(values.quantity)!
    const unitCost = values.unitCost?.trim() ? parseIntegerInput(values.unitCost) : null
    const note = values.note?.trim() || null
    try {
      await inventories.importStock({
        branchId,
        productId: row.productId,
        quantity,
        unitCost,
        note,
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
      title={`Nhập hàng – ${row.name}`}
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
        <div className="feature-form-grid">
          <Form.Item
            name="quantity"
            label="Số lượng nhập"
            rules={[
              { required: true, whitespace: true, message: 'Vui lòng nhập số lượng.' },
              integerRangeRule(
                1,
                MAX_IMPORT_QTY,
                'Số lượng nhập phải là số nguyên.',
                'Số lượng nhập phải từ 1 đến 100.000.',
              ),
            ]}
          >
            <Input inputMode="numeric" placeholder="Ví dụ: 48" />
          </Form.Item>
          <Form.Item
            name="unitCost"
            label="Giá nhập (VND, tùy chọn)"
            rules={[
              integerRangeRule(
                0,
                MAX_JAVA_INT,
                'Giá nhập phải là số nguyên.',
                'Giá nhập không được âm.',
              ),
            ]}
          >
            <Input inputMode="numeric" placeholder="Ví dụ: 6000" />
          </Form.Item>
        </div>
        <Form.Item
          name="note"
          label="Ghi chú (tùy chọn)"
          rules={[
            {
              validator: (_, value: string | undefined) =>
                !value || value.trim().length <= 500
                  ? Promise.resolve()
                  : Promise.reject(new Error('Ghi chú tối đa 500 ký tự.')),
            },
          ]}
        >
          <Input.TextArea rows={2} placeholder="Ví dụ: Nhập lô đầu tháng" />
        </Form.Item>
        <div className="feature-form-actions">
          <Button disabled={saving} onClick={onClose} style={{ minHeight: 40 }}>
            Hủy
          </Button>
          <Button type="primary" htmlType="submit" loading={saving} style={{ minHeight: 40 }}>
            Xác nhận nhập
          </Button>
        </div>
      </Form>
    </Modal>
  )
}
