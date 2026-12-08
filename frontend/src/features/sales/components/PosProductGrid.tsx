import { ReloadOutlined, SearchOutlined, ShoppingCartOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, Input, Skeleton, Tag, Typography } from 'antd'
import { useState, type FormEvent } from 'react'
import { formatPosVnd } from '../api/pos-api'
import type { PosProductDto } from '../types/pos'

export interface PosProductGridProps {
  products: PosProductDto[]
  loading: boolean
  error?: string
  disabled?: boolean
  onSearch: (keyword: string) => void
  onReload: () => void
  onAdd: (product: PosProductDto) => void
}

/**
 * Lưới sản phẩm bán tại quầy M-12b: hiển thị tồn kho, món hết hàng mờ và vô hiệu hóa thêm vào giỏ.
 */
export function PosProductGrid({
  products,
  loading,
  error,
  disabled = false,
  onSearch,
  onReload,
  onAdd,
}: PosProductGridProps) {
  const [keyword, setKeyword] = useState('')

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    onSearch(keyword)
  }

  return (
    <Card
      title="Sản phẩm đang bán"
      size="small"
      extra={
        <Button icon={<ReloadOutlined />} size="small" onClick={onReload}>
          Tải lại
        </Button>
      }
    >
      <form className="feature-filters" onSubmit={handleSubmit}>
        <div className="feature-filter">
          <label htmlFor="pos-product-search">Tìm sản phẩm</label>
          <Input
            id="pos-product-search"
            aria-label="Tìm sản phẩm bán"
            placeholder="Nhập tên hoặc mã SKU"
            prefix={<SearchOutlined />}
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
          />
        </div>
        <Button type="primary" htmlType="submit">
          Tìm
        </Button>
      </form>

      {error && (
        <Alert
          type="error"
          showIcon
          title={error}
          action={
            <Button size="small" onClick={onReload}>
              Thử lại
            </Button>
          }
          style={{ marginBottom: 12 }}
        />
      )}

      {loading ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : !products.length ? (
        <Empty description="Không có sản phẩm phù hợp để bán." />
      ) : (
        <div className="pos-product-grid">
          {products.map((product) => {
            const outOfStock = product.quantity <= 0
            const unitLabel = product.unit?.trim()
            return (
              <div
                key={product.productId}
                data-testid={`pos-product-${product.productId}`}
                className={
                  outOfStock ? 'pos-product-card pos-product-card--out' : 'pos-product-card'
                }
              >
                <div className="pos-product-card__head">
                  <Typography.Text strong>{product.name}</Typography.Text>
                  <Tag color={outOfStock ? 'red' : 'blue'}>
                    {outOfStock
                      ? 'Hết hàng'
                      : `Tồn: ${product.quantity}${unitLabel ? ` ${unitLabel}` : ''}`}
                  </Tag>
                </div>
                <Typography.Text type="secondary">SKU: {product.sku}</Typography.Text>
                <div className="pos-product-card__foot">
                  <Typography.Text strong>{formatPosVnd(product.price)}</Typography.Text>
                  <Button
                    type="primary"
                    size="small"
                    icon={<ShoppingCartOutlined />}
                    aria-label={`Thêm ${product.name}`}
                    disabled={outOfStock || disabled}
                    onClick={() => onAdd(product)}
                  >
                    Thêm
                  </Button>
                </div>
              </div>
            )
          })}
        </div>
      )}
    </Card>
  )
}
