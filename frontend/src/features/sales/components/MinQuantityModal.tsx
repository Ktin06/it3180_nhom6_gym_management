import { Alert, Button, Form, Input, Modal, Typography } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { extractFieldErrors, integerRangeRule, parseIntegerInput } from '../sales-format'
import type { InventoriesGateway, InventoryRowDto } from '../types/sales'

const MAX_MIN_QTY = 100_000
const VALIDATED_FIELDS = ['minQuantity'] as const

interface MinQuantityFormValues {
  minQuantity: string
}

/** Hộp thoại đặt mức cảnh báo sắp hết hàng theo chi nhánh (UC-F12.3 A1, BR-F12-06). */
export function MinQuantityModal({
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
  const [form] = Form.useForm<MinQuantityFormValues>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string>()

  async function submit(values: MinQuantityFormValues) {
    setSaving(true)
    setError(undefined)
    const minQuantity = parseIntegerInput(values.minQuantity)!
    try {
      await inventories.setMinQuantity({
        branchId,
        productId: row.productId,
        minQuantity,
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
      title={`Mức cảnh báo – ${row.name}`}
      onCancel={saving ? undefined : onClose}
      closable={!saving}
      mask={{ closable: !saving }}
      width={480}
      footer={null}
    >
      <Typography.Paragraph type="secondary" style={{ marginBottom: 16 }}>
        Mã hàng: <strong>{row.sku}</strong> · Tồn hiện tại: <strong>{row.quantity}</strong> · Mức
        cảnh báo hiện tại: <strong>{row.minQuantity}</strong>
      </Typography.Paragraph>
      <Form
        form={form}
        layout="vertical"
        disabled={saving}
        onFinish={submit}
        initialValues={{ minQuantity: String(row.minQuantity) }}
      >
        {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
        <Form.Item
          name="minQuantity"
          label="Mức cảnh báo mới"
          extra="Nhập 0 để tắt cảnh báo Sắp hết (vẫn báo Hết hàng khi tồn bằng 0)."
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập mức cảnh báo.' },
            integerRangeRule(
              0,
              MAX_MIN_QTY,
              'Mức cảnh báo phải là số nguyên.',
              'Mức cảnh báo phải từ 0 đến 100.000.',
            ),
          ]}
        >
          <Input inputMode="numeric" placeholder="Ví dụ: 24" />
        </Form.Item>
        <div className="feature-form-actions">
          <Button disabled={saving} onClick={onClose} style={{ minHeight: 40 }}>
            Hủy
          </Button>
          <Button type="primary" htmlType="submit" loading={saving} style={{ minHeight: 40 }}>
            Lưu mức cảnh báo
          </Button>
        </div>
      </Form>
    </Modal>
  )
}
