import { PrinterOutlined } from '@ant-design/icons'
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Input,
  Popconfirm,
  Radio,
  Space,
  Spin,
  Tag,
  Typography,
} from 'antd'
import axios from 'axios'
import { useEffect, useState } from 'react'
import type { PaymentMethod, VietQrPayment } from '../../invoices/types/invoice'
import { useInvoicePdf } from '../../invoices/use-invoice-pdf'
import { formatPosVnd, posErrorMessage } from '../api/pos-api'
import type { PosGateway, PosInvoiceDto } from '../types/pos'

export interface PosCheckoutPanelProps {
  invoice: PosInvoiceDto
  api: PosGateway
  onInvoiceUpdated: (next: PosInvoiceDto) => void
  onPaidSuccess: () => void
  onResetOrder: () => void
}

const STATUS_LABEL: Record<PosInvoiceDto['status'], { text: string; color: string }> = {
  PENDING: { text: 'Chờ thanh toán', color: 'gold' },
  PAID: { text: 'Đã thanh toán', color: 'green' },
  CANCELLED: { text: 'Đã hủy', color: 'default' },
  REFUNDED: { text: 'Đã hoàn tiền', color: 'volcano' },
}

/**
 * Khung thanh toán POS ngay trên M-12b sau khi lập hóa đơn:
 * tóm tắt hóa đơn, áp/gỡ mã giảm giá (hợp đồng M-14b T059), VietQR/tiền mặt, thu tiền, hủy và in PDF.
 */
export function PosCheckoutPanel({
  invoice,
  api,
  onInvoiceUpdated,
  onPaidSuccess,
  onResetOrder,
}: PosCheckoutPanelProps) {
  const [promoCodeInput, setPromoCodeInput] = useState('')
  const [promoBusy, setPromoBusy] = useState(false)
  const [promoError, setPromoError] = useState<string>()

  const [method, setMethod] = useState<PaymentMethod>('CASH')
  const [transactionRef, setTransactionRef] = useState('')
  const [vietQrState, setVietQrState] = useState<{
    invoiceId: number
    data?: VietQrPayment
    error?: string
  }>()
  const [paying, setPaying] = useState(false)
  const [cancelling, setCancelling] = useState(false)
  const [actionError, setActionError] = useState<string>()
  const [needCancelHint, setNeedCancelHint] = useState(false)
  const [successMessage, setSuccessMessage] = useState<string>()

  const pdf = useInvoicePdf(api.pdf)

  useEffect(() => {
    if (method !== 'BANK_TRANSFER' || invoice.status !== 'PENDING') return
    let active = true
    api.vietqr(invoice.invoiceId).then(
      (data) => active && setVietQrState({ invoiceId: invoice.invoiceId, data }),
      (error: unknown) =>
        active && setVietQrState({ invoiceId: invoice.invoiceId, error: posErrorMessage(error) }),
    )
    return () => {
      active = false
    }
  }, [api, invoice.invoiceId, invoice.status, method])

  const loadingQr =
    method === 'BANK_TRANSFER' &&
    invoice.status === 'PENDING' &&
    vietQrState?.invoiceId !== invoice.invoiceId
  const currentVietQr =
    vietQrState?.invoiceId === invoice.invoiceId ? vietQrState : undefined

  async function handleApplyPromotion() {
    const trimmed = promoCodeInput.trim()
    if (!trimmed) {
      setPromoError('Vui lòng nhập mã giảm giá.')
      return
    }
    setPromoBusy(true)
    setPromoError(undefined)
    try {
      const updated = await api.applyPromotion(invoice.invoiceId, trimmed)
      onInvoiceUpdated({
        ...invoice,
        promotionId: updated.promotionId,
        promotionCode: updated.promotionCode,
        subtotal: updated.subtotal,
        discount: updated.discount,
        total: updated.total,
      })
      setPromoCodeInput('')
    } catch (error) {
      setPromoError(posErrorMessage(error))
    } finally {
      setPromoBusy(false)
    }
  }

  async function handleRemovePromotion() {
    setPromoBusy(true)
    setPromoError(undefined)
    try {
      const updated = await api.removePromotion(invoice.invoiceId)
      onInvoiceUpdated({
        ...invoice,
        promotionId: updated.promotionId,
        promotionCode: updated.promotionCode,
        subtotal: updated.subtotal,
        discount: updated.discount,
        total: updated.total,
      })
    } catch (error) {
      setPromoError(posErrorMessage(error))
    } finally {
      setPromoBusy(false)
    }
  }

  async function handlePay() {
    if (paying || invoice.status !== 'PENDING') return
    setPaying(true)
    setActionError(undefined)
    setNeedCancelHint(false)
    try {
      const res = await api.pay(invoice.invoiceId, {
        method,
        ...(method === 'BANK_TRANSFER' && transactionRef.trim()
          ? { transactionRef: transactionRef.trim() }
          : {}),
      })
      onInvoiceUpdated({ ...invoice, status: res.status })
      setSuccessMessage(`Đã thu tiền hóa đơn ${res.invoiceCode}.`)
      onPaidSuccess()
    } catch (error) {
      const status = axios.isAxiosError(error) ? error.response?.status : undefined
      setActionError(posErrorMessage(error))
      if (status === 422) {
        setNeedCancelHint(true)
      }
    } finally {
      setPaying(false)
    }
  }

  async function handleCancel() {
    if (cancelling || invoice.status !== 'PENDING') return
    setCancelling(true)
    setActionError(undefined)
    setNeedCancelHint(false)
    try {
      const res = await api.cancelInvoice(invoice.invoiceId)
      onInvoiceUpdated({ ...invoice, status: res.status })
      setSuccessMessage(`Đã hủy hóa đơn ${res.code}.`)
    } catch (error) {
      setActionError(posErrorMessage(error))
    } finally {
      setCancelling(false)
    }
  }

  const statusMeta = STATUS_LABEL[invoice.status]

  return (
    <Card
      title={
        <Space>
          <span>Hóa đơn</span>
          <strong>{invoice.invoiceCode}</strong>
          <Tag color={statusMeta.color}>{statusMeta.text}</Tag>
        </Space>
      }
      size="small"
    >
      <Descriptions column={1} size="small" bordered style={{ marginBottom: 12 }}>
        <Descriptions.Item label="Chi tiết món">
          {invoice.items.map((line) => (
            <div key={line.invoiceItemId}>
              {line.description} × {line.quantity} — {formatPosVnd(line.amount)}
            </div>
          ))}
        </Descriptions.Item>
        <Descriptions.Item label="Tạm tính">{formatPosVnd(invoice.subtotal)}</Descriptions.Item>
        <Descriptions.Item label="Giảm giá">{formatPosVnd(invoice.discount)}</Descriptions.Item>
        <Descriptions.Item label="Tổng thanh toán">
          <strong>{formatPosVnd(invoice.total)}</strong>
        </Descriptions.Item>
      </Descriptions>

      {invoice.status === 'PENDING' && (
        <div className="pos-promo-box">
          {invoice.promotionCode ? (
            <Space wrap>
              <Typography.Text strong>
                Đã áp mã {invoice.promotionCode}: −{formatPosVnd(invoice.discount)}
              </Typography.Text>
              <Button size="small" loading={promoBusy} onClick={() => void handleRemovePromotion()}>
                Gỡ mã
              </Button>
            </Space>
          ) : (
            <div className="feature-filters" style={{ marginBottom: 0 }}>
              <div className="feature-filter">
                <label htmlFor="pos-promo-input">Mã giảm giá</label>
                <Input
                  id="pos-promo-input"
                  aria-label="Mã giảm giá"
                  placeholder="Nhập mã giảm giá (M-14b)"
                  value={promoCodeInput}
                  disabled={promoBusy || paying}
                  onChange={(e) => setPromoCodeInput(e.target.value)}
                />
              </div>
              <Button loading={promoBusy} disabled={paying} onClick={() => void handleApplyPromotion()}>
                Áp dụng mã
              </Button>
            </div>
          )}
          {promoError && (
            <Alert type="error" showIcon title={promoError} style={{ marginTop: 8 }} />
          )}
        </div>
      )}

      {successMessage && (
        <Alert type="success" showIcon title={successMessage} style={{ marginBottom: 12 }} />
      )}

      {actionError && (
        <Alert
          type="error"
          showIcon
          title={actionError}
          description={
            needCancelHint
              ? 'Vui lòng bấm "Hủy hóa đơn" bên dưới và lập lại hóa đơn mới theo tồn kho hiện tại.'
              : undefined
          }
          style={{ marginBottom: 12 }}
        />
      )}

      {pdf.error && (
        <Alert type="error" showIcon title={pdf.error} style={{ marginBottom: 12 }} />
      )}

      {invoice.status === 'PENDING' && (
        <Space orientation="vertical" style={{ width: '100%' }} size="middle">
          <div>
            <Typography.Text strong style={{ display: 'block', marginBottom: 6 }}>
              Phương thức thanh toán
            </Typography.Text>
            <Radio.Group
              value={method}
              onChange={(e) => {
                setMethod(e.target.value as PaymentMethod)
                setActionError(undefined)
              }}
            >
              <Radio value="CASH">Tiền mặt</Radio>
              <Radio value="BANK_TRANSFER">Chuyển khoản (VietQR)</Radio>
            </Radio.Group>
          </div>

          {method === 'BANK_TRANSFER' && (
            <Card size="small">
              {loadingQr ? (
                <Spin />
              ) : currentVietQr?.error ? (
                <Alert type="error" showIcon title={currentVietQr.error} />
              ) : currentVietQr?.data ? (
                <Space orientation="vertical" style={{ width: '100%' }} size="small">
                  {currentVietQr.data.qrImageUrl && (
                    <img
                      src={currentVietQr.data.qrImageUrl}
                      alt={`Mã VietQR ${currentVietQr.data.invoiceCode}`}
                      style={{ maxWidth: 200, width: '100%' }}
                    />
                  )}
                  <Typography.Text>
                    {currentVietQr.data.bankName} · {currentVietQr.data.accountNo} (
                    {currentVietQr.data.accountName})
                  </Typography.Text>
                  <Typography.Text>
                    Nội dung CK: <strong>{currentVietQr.data.transferContent}</strong>
                  </Typography.Text>
                  <Input
                    aria-label="Mã giao dịch chuyển khoản"
                    placeholder="Mã giao dịch (tùy chọn)"
                    value={transactionRef}
                    onChange={(e) => setTransactionRef(e.target.value)}
                  />
                </Space>
              ) : null}
            </Card>
          )}

          <Space wrap>
            <Button type="primary" loading={paying} disabled={cancelling} onClick={() => void handlePay()}>
              Thu tiền
            </Button>
            <Popconfirm
              title="Xác nhận hủy hóa đơn?"
              description="Hóa đơn chờ bị hủy sẽ không trừ tồn kho."
              okText="Xác nhận hủy"
              cancelText="Đóng"
              okButtonProps={{ danger: true }}
              onConfirm={() => void handleCancel()}
            >
              <Button danger loading={cancelling} disabled={paying}>
                Hủy hóa đơn
              </Button>
            </Popconfirm>
          </Space>
        </Space>
      )}

      {invoice.status !== 'PENDING' && (
        <Space wrap>
          {invoice.status === 'PAID' && (
            <Button
              type="primary"
              icon={<PrinterOutlined />}
              loading={pdf.exporting}
              onClick={() => void pdf.exportPdf(invoice.invoiceId, `hoa-don-${invoice.invoiceCode}.pdf`)}
            >
              In hóa đơn
            </Button>
          )}
          <Button onClick={onResetOrder}>Bán đơn mới</Button>
        </Space>
      )}
    </Card>
  )
}
