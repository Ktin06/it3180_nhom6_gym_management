import { Alert, Button, Form, Input, Modal } from 'antd'
import { useState } from 'react'
import { errorMessage } from '../../../services/api-error'
import { extractFieldErrors, integerRangeRule, parseIntegerInput } from '../sales-format'
import type { InventoryRowDto, ProductsGateway } from '../types/sales'

const MAX_PRICE = 100_000_000
const SKU_PATTERN = /^[A-Z0-9-]{1,50}$/
const VALIDATED_FIELDS = ['sku', 'name', 'unit', 'price'] as const

interface ProductFormValues {
  sku: string
  name: string
  unit?: string
  price: string
}

/** Hộp thoại thêm hoặc sửa sản phẩm danh mục chung (chỉ chủ chuỗi, UC-F12.1). */
export function ProductFormModal({
  product,
  products,
  onClose,
  onSaved,
}: {
  product: InventoryRowDto | null
  products: ProductsGateway
  onClose: () => void
  onSaved: () => void
}) {
  const [form] = Form.useForm<ProductFormValues>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string>()

  async function submit(values: ProductFormValues) {
    setSaving(true)
    setError(undefined)
    const price = parseIntegerInput(values.price)!
    const unit = values.unit?.trim() || null
    const name = values.name.trim()
    try {
      if (product) {
        await products.update(product.productId, { name, unit, price })
      } else {
        await products.create({ sku: values.sku.trim(), name, unit, price })
      }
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
      title={product ? `Sửa sản phẩm ${product.sku}` : 'Thêm sản phẩm'}
      onCancel={saving ? undefined : onClose}
      closable={!saving}
      mask={{ closable: !saving }}
      width={560}
      footer={null}
    >
      <Form
        form={form}
        layout="vertical"
        disabled={saving}
        onFinish={submit}
        initialValues={
          product
            ? {
                sku: product.sku,
                name: product.name,
                unit: product.unit ?? '',
                price: String(product.price),
              }
            : undefined
        }
      >
        {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
        <div className="feature-form-grid">
          <Form.Item
            name="sku"
            label="Mã hàng (SKU)"
            rules={
              product
                ? undefined
                : [
                    { required: true, whitespace: true, message: 'Vui lòng nhập mã hàng.' },
                    {
                      validator: (_, value: string | undefined) => {
                        const normalized = value?.trim().toUpperCase() ?? ''
                        if (!normalized) return Promise.resolve()
                        if (normalized.length > 50) {
                          return Promise.reject(new Error('Mã hàng tối đa 50 ký tự.'))
                        }
                        return SKU_PATTERN.test(normalized)
                          ? Promise.resolve()
                          : Promise.reject(
                              new Error('Mã hàng chỉ gồm chữ A–Z không dấu, số và dấu gạch ngang.'),
                            )
                      },
                    },
                  ]
            }
          >
            <Input disabled={Boolean(product)} placeholder="Ví dụ: NUOC-SUOI-500" />
          </Form.Item>
          <Form.Item
            name="unit"
            label="Đơn vị tính"
            rules={[
              {
                validator: (_, value: string | undefined) =>
                  !value || value.trim().length <= 20
                    ? Promise.resolve()
                    : Promise.reject(new Error('Đơn vị tính tối đa 20 ký tự.')),
              },
            ]}
          >
            <Input placeholder="Ví dụ: chai, đôi, cái" />
          </Form.Item>
        </div>
        <Form.Item
          name="name"
          label="Tên sản phẩm"
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập tên sản phẩm.' },
            {
              validator: (_, value: string | undefined) =>
                !value || value.trim().length <= 255
                  ? Promise.resolve()
                  : Promise.reject(new Error('Tên sản phẩm tối đa 255 ký tự.')),
            },
          ]}
        >
          <Input placeholder="Ví dụ: Nước suối 500ml" />
        </Form.Item>
        <Form.Item
          name="price"
          label="Giá bán (VND)"
          rules={[
            { required: true, whitespace: true, message: 'Vui lòng nhập giá bán.' },
            integerRangeRule(
              0,
              MAX_PRICE,
              'Giá bán phải là số nguyên.',
              'Giá bán phải từ 0 đến 100.000.000 đ.',
            ),
          ]}
        >
          <Input inputMode="numeric" placeholder="Ví dụ: 10000" />
        </Form.Item>
        <div className="feature-form-actions">
          <Button disabled={saving} onClick={onClose} style={{ minHeight: 40 }}>
            Hủy
          </Button>
          <Button type="primary" htmlType="submit" loading={saving} style={{ minHeight: 40 }}>
            Lưu sản phẩm
          </Button>
        </div>
      </Form>
    </Modal>
  )
}
