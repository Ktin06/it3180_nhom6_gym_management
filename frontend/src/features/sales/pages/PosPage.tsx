import { Alert, Typography } from 'antd'
import { useCallback, useContext, useEffect, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import '../../../components/feature-pages.css'
import { createMockPosApi } from '../api/mock-pos'
import { posApi, posErrorMessage } from '../api/pos-api'
import { POS_MAX_CART_LINES, POS_MAX_ITEM_QTY, PosCart } from '../components/PosCart'
import { PosCheckoutPanel } from '../components/PosCheckoutPanel'
import { PosProductGrid } from '../components/PosProductGrid'
import type { PosCartItem, PosGateway, PosInvoiceDto, PosProductDto } from '../types/pos'
import './PosPage.css'

export interface PosPageProps {
  api?: PosGateway
  role?: Role
  initialCart?: PosCartItem[]
}

const defaultPosApi: PosGateway =
  import.meta.env.DEV && import.meta.env.VITE_F12_MOCK === 'true' ? createMockPosApi() : posApi

/**
 * Màn hình bán hàng tại quầy M-12b (`/ban-hang`, F12) cho Lễ tân và Quản lý chi nhánh.
 */
export function PosPage({
  api = defaultPosApi,
  role: roleProp,
  initialCart = [],
}: PosPageProps = {}) {
  const auth = useContext(AuthContext)
  const role: Role | undefined = roleProp ?? auth?.user?.role
  const canAccess = role === 'RECEPTIONIST' || role === 'BRANCH_MANAGER'

  const [searchTerm, setSearchTerm] = useState('')
  const [reloadNonce, setReloadNonce] = useState(0)
  const [productLoadState, setProductLoadState] = useState<{
    key: string
    products?: PosProductDto[]
    error?: unknown
  }>()

  const [cart, setCart] = useState<PosCartItem[]>(initialCart)
  const [limitWarning, setLimitWarning] = useState<string>()
  const [creatingInvoice, setCreatingInvoice] = useState(false)
  const [invoiceError, setInvoiceError] = useState<string>()
  const [activeInvoice, setActiveInvoice] = useState<PosInvoiceDto | null>(null)

  const reqKey = JSON.stringify({ q: searchTerm, nonce: reloadNonce })

  useEffect(() => {
    if (!canAccess) return
    let active = true
    api.listProducts(searchTerm).then(
      (products) => active && setProductLoadState({ key: reqKey, products }),
      (error: unknown) => active && setProductLoadState({ key: reqKey, error }),
    )
    return () => {
      active = false
    }
  }, [api, canAccess, reqKey, searchTerm])

  const handleRefreshProducts = useCallback(() => {
    setReloadNonce((n) => n + 1)
  }, [])

  if (!canAccess) {
    return (
      <section className="feature-page" aria-labelledby="pos-denied-heading">
        <Typography.Title level={2} id="pos-denied-heading">
          Bán hàng tại quầy
        </Typography.Title>
        <Alert
          type="error"
          showIcon
          title="Bạn không có quyền truy cập màn hình bán hàng tại quầy."
          description="Chỉ Lễ tân và Quản lý chi nhánh được phép lập hóa đơn và thu tiền sản phẩm."
        />
      </section>
    )
  }

  const currentProducts = productLoadState?.key === reqKey ? productLoadState : undefined
  const loadingProducts = !currentProducts
  const products = currentProducts?.products ?? []
  const productsError = currentProducts?.error ? posErrorMessage(currentProducts.error) : undefined
  const hasPendingInvoice = activeInvoice?.status === 'PENDING'
  const stockByProductId = new Map(products.map((product) => [product.productId, product.quantity]))
  const cartWithFreshStock = cart.map((item) => {
    const latestStock = stockByProductId.get(item.productId)
    return latestStock !== undefined ? { ...item, quantity: latestStock } : item
  })

  function handleAddToCart(product: PosProductDto) {
    if (product.quantity <= 0 || hasPendingInvoice || creatingInvoice) return
    setLimitWarning(undefined)
    setInvoiceError(undefined)
    setCart((prev) => {
      const existing = prev.find((it) => it.productId === product.productId)
      if (existing) {
        return prev.map((it) =>
          it.productId === product.productId
            ? { ...it, cartQuantity: Math.min(POS_MAX_ITEM_QTY, it.cartQuantity + 1) }
            : it,
        )
      }
      if (prev.length >= POS_MAX_CART_LINES) {
        setLimitWarning(`Tối đa ${POS_MAX_CART_LINES} dòng sản phẩm trong một hóa đơn.`)
        return prev
      }
      return [...prev, { ...product, cartQuantity: 1 }]
    })
  }

  function handleChangeQuantity(productId: number, quantity: number) {
    setCart((prev) =>
      prev.map((it) => (it.productId === productId ? { ...it, cartQuantity: quantity } : it)),
    )
  }

  function handleRemoveItem(productId: number) {
    setLimitWarning(undefined)
    setCart((prev) => prev.filter((it) => it.productId !== productId))
  }

  async function handleCreateInvoice() {
    if (!cart.length || creatingInvoice || hasPendingInvoice) return
    setCreatingInvoice(true)
    setInvoiceError(undefined)
    try {
      const created = await api.createInvoice(
        cart.map((it) => ({ productId: it.productId, quantity: it.cartQuantity })),
      )
      setActiveInvoice(created)
    } catch (error) {
      setInvoiceError(posErrorMessage(error))
    } finally {
      setCreatingInvoice(false)
    }
  }

  return (
    <section className="feature-page" aria-labelledby="pos-heading">
      <div className="feature-heading">
        <div>
          <Typography.Title level={2} id="pos-heading" style={{ marginBottom: 4 }}>
            Bán hàng tại quầy
          </Typography.Title>
          <Typography.Text type="secondary">
            Chọn sản phẩm, lập hóa đơn khách lẻ, áp mã giảm giá và thu tiền trực tiếp (M-12b)
          </Typography.Text>
        </div>
      </div>

      {import.meta.env.DEV && import.meta.env.VITE_F12_MOCK === 'true' && (
        <Alert
          type="warning"
          showIcon
          title="Dữ liệu minh họa"
          description="Đang chạy chế độ dữ liệu giả (VITE_F12_MOCK=true)."
          style={{ marginBottom: 16 }}
        />
      )}

      <div className="feature-content">
        <div className="pos-layout">
          <PosProductGrid
            products={products}
            loading={loadingProducts}
            error={productsError}
            disabled={hasPendingInvoice || creatingInvoice}
            onSearch={(q) => setSearchTerm(q)}
            onReload={handleRefreshProducts}
            onAdd={handleAddToCart}
          />

          <div className="pos-sidebar">
            {invoiceError && (
              <Alert
                type="error"
                showIcon
                title={invoiceError}
                closable
                onClose={() => setInvoiceError(undefined)}
              />
            )}

            <PosCart
              items={cartWithFreshStock}
              limitWarning={limitWarning}
              creating={creatingInvoice}
              disabled={hasPendingInvoice}
              onChangeQuantity={handleChangeQuantity}
              onRemove={handleRemoveItem}
              onCreateInvoice={() => void handleCreateInvoice()}
            />

            {activeInvoice && (
              <PosCheckoutPanel
                key={activeInvoice.invoiceId}
                invoice={activeInvoice}
                api={api}
                onInvoiceUpdated={setActiveInvoice}
                onPaidSuccess={() => {
                  setCart([])
                  handleRefreshProducts()
                }}
                onCancelSuccess={handleRefreshProducts}
                onResetOrder={() => {
                  if (activeInvoice.status !== 'PAID') {
                    setCart([])
                  }
                  setActiveInvoice(null)
                  setInvoiceError(undefined)
                  setLimitWarning(undefined)
                }}
              />
            )}
          </div>
        </div>
      </div>
    </section>
  )
}
