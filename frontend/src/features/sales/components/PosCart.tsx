import { DeleteOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, InputNumber, Space, Typography } from 'antd'
import { formatPosVnd } from '../api/pos-api'
import type { PosCartItem } from '../types/pos'

export const POS_MAX_CART_LINES = 30
export const POS_MAX_ITEM_QTY = 999

export interface PosCartProps {
  items: PosCartItem[]
  limitWarning?: string
  creating: boolean
  disabled?: boolean
  onChangeQuantity: (productId: number, quantity: number) => void
  onRemove: (productId: number) => void
  onCreateInvoice: () => void
}

/**
 * Giỏ hàng bán tại quầy (1–999 sản phẩm/dòng, tối đa 30 dòng): tạm tính chỉ để xem,
 * tổng tiền chính thức do máy chủ tính khi lập hóa đơn.
 */
export function PosCart({
  items,
  limitWarning,
  creating,
  disabled = false,
  onChangeQuantity,
  onRemove,
  onCreateInvoice,
}: PosCartProps) {
  const estimatedSubtotal = items.reduce((sum, item) => sum + item.price * item.cartQuantity, 0)

  return (
    <Card title={`Giỏ hàng (${items.length}/${POS_MAX_CART_LINES} dòng)`} size="small">
      {limitWarning && (
        <Alert type="warning" showIcon title={limitWarning} style={{ marginBottom: 12 }} />
      )}

      {!items.length ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có sản phẩm nào trong giỏ." />
      ) : (
        <Space orientation="vertical" style={{ width: '100%' }} size="small">
          {items.map((item) => {
            const unitLabel = item.unit?.trim()
            return (
              <div key={item.productId} className="pos-cart-row">
                <div className="pos-cart-row__info">
                  <Typography.Text strong>{item.name}</Typography.Text>
                  <Typography.Text type="secondary">
                    {formatPosVnd(item.price)}
                    {unitLabel ? ` / ${unitLabel}` : ''} · Tồn: {item.quantity}
                  </Typography.Text>
                </div>
                <div className="pos-cart-row__actions">
                  <InputNumber
                    min={1}
                    max={POS_MAX_ITEM_QTY}
                    aria-label={`Số lượng ${item.name}`}
                    value={item.cartQuantity}
                    disabled={disabled || creating}
                    onChange={(val) => {
                      if (typeof val === 'number' && Number.isInteger(val)) {
                        const bounded = Math.min(POS_MAX_ITEM_QTY, Math.max(1, val))
                        onChangeQuantity(item.productId, bounded)
                      }
                    }}
                  />
                  <Button
                    size="small"
                    danger
                    icon={<DeleteOutlined />}
                    aria-label={`Xóa ${item.name}`}
                    disabled={disabled || creating}
                    onClick={() => onRemove(item.productId)}
                  />
                </div>
              </div>
            )
          })}

          <div className="pos-cart-summary">
            <div>
              <Typography.Text type="secondary">Tạm tính (tham khảo):</Typography.Text>{' '}
              <Typography.Text strong>{formatPosVnd(estimatedSubtotal)}</Typography.Text>
            </div>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>
              Tạm tính chỉ để xem; giá và giảm giá chính thức do máy chủ tính khi lập hóa đơn.
            </Typography.Text>
          </div>

          <Button
            type="primary"
            block
            loading={creating}
            disabled={disabled || !items.length}
            onClick={onCreateInvoice}
          >
            Lập hóa đơn
          </Button>
        </Space>
      )}
    </Card>
  )
}
