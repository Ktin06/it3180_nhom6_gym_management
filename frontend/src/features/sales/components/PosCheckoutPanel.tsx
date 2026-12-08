import { PrinterOutlined, ReloadOutlined } from '@ant-design/icons'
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
import { useEffect, useEffectEvent, useState } from 'react'
import type { InvoiceDetail, PaymentMethod, VietQrPayment } from '../../invoices/types/invoice'
import { useInvoicePdf } from '../../invoices/use-invoice-pdf'
import { PromotionCodeInput } from '../../promotions/components/PromotionCodeInput'
import type { InvoiceDiscountDto } from '../../promotions/types/promotion'
import { formatPosVnd, posErrorMessage } from '../api/pos-api'
import type { PosGateway, PosInvoiceDto } from '../types/pos'

export interface PosCheckoutPanelProps {
  invoice: PosInvoiceDto
  api: PosGateway
  onInvoiceUpdated: (next: PosInvoiceDto) => void
  onPaidSuccess: () => void
  onCancelSuccess?: () => void
  onResetOrder: () => void
}

const STATUS_LABEL: Record<PosInvoiceDto['status'], { text: string; color: string }> = {
  PENDING: { text: 'Chờ thanh toán', color: 'gold' },
  PAID: { text: 'Đã thanh toán', color: 'green' },
  CANCELLED: { text: 'Đã hủy', color: 'default' },
  REFUNDED: { text: 'Đã hoàn tiền', color: 'volcano' },
}

function syncInvoiceFromDetail(current: PosInvoiceDto, detail: InvoiceDetail): PosInvoiceDto {
  const itemsById = new Map(detail.items.map((item) => [item.id, item]))
  return {
    ...current,
    invoiceCode: detail.code,
    status: detail.status,
    promotionCode: detail.promotionCode ?? null,
    subtotal: detail.subtotal,
    discount: detail.discount,
    total: detail.total,
    items: current.items.map((item) => {
      const fresh = itemsById.get(item.invoiceItemId)
      return fresh
        ? {
            ...item,
            description: fresh.description,
            quantity: fresh.quantity,
            unitPrice: fresh.unitPrice,
            amount: fresh.amount,
            discountAmount: fresh.discountAmount,
          }
        : item
    }),
  }
}

/**
 * Khung thanh toán POS ngay trên M-12b sau khi lập hóa đơn:
 * tóm tắt hóa đơn, áp/gỡ mã giảm giá dùng chung (M-14b), VietQR/tiền mặt, thu tiền, hủy và in PDF.
 */
export function PosCheckoutPanel({
  invoice,
  api,
  onInvoiceUpdated,
  onPaidSuccess,
  onCancelSuccess,
  onResetOrder,
}: PosCheckoutPanelProps) {
  const [promoBusy, setPromoBusy] = useState(false)

  const [method, setMethod] = useState<PaymentMethod>('CASH')
  const [transactionRef, setTransactionRef] = useState('')
  const [qrVersion, setQrVersion] = useState(0)
  const [qrImageFailed, setQrImageFailed] = useState(false)
  const [vietQrState, setVietQrState] = useState<{
    invoiceId: number
    invoiceTotal: number
    requestVersion: number
    data?: VietQrPayment
    error?: string
  }>()
  const [paying, setPaying] = useState(false)
  const [cancelling, setCancelling] = useState(false)
  const [actionError, setActionError] = useState<string>()
  const [needCancelHint, setNeedCancelHint] = useState(false)
  const [successMessage, setSuccessMessage] = useState<string>()
  const [paidAmount, setPaidAmount] = useState<number>()

  const pdf = useInvoicePdf(api.pdf)

  function notifyTerminalStatus(status: PosInvoiceDto['status'] | undefined) {
    if (status === 'PAID') {
      onPaidSuccess()
    } else if (status === 'CANCELLED') {
      onCancelSuccess?.()
    }
  }

  /** Đọc lại hóa đơn khi thao tác bị từ chối hoặc mất phản hồi. */
  async function reloadInvoice(): Promise<PosInvoiceDto['status'] | undefined> {
    try {
      const detail = await api.invoiceDetail(invoice.invoiceId)
      onInvoiceUpdated(syncInvoiceFromDetail(invoice, detail))
      return detail.status
    } catch {
      return undefined // giữ thông báo lỗi đang hiện để lễ tân thử lại
    }
  }

  const syncNonPendingFromEffect = useEffectEvent((synced: PosInvoiceDto) => {
    onInvoiceUpdated(synced)
    notifyTerminalStatus(synced.status)
  })

  const reloadAfterQrRejected = useEffectEvent(async () => {
    notifyTerminalStatus(await reloadInvoice())
  })

  const currentVietQr =
    vietQrState?.invoiceId === invoice.invoiceId &&
    vietQrState?.invoiceTotal === invoice.total &&
    vietQrState?.requestVersion === qrVersion
      ? vietQrState
      : undefined
  const loadingQr = method === 'BANK_TRANSFER' && invoice.status === 'PENDING' && !currentVietQr
  const bankTransferBlocked = method === 'BANK_TRANSFER' && !currentVietQr?.data

  useEffect(() => {
    if (method !== 'BANK_TRANSFER' || invoice.status !== 'PENDING' || promoBusy || currentVietQr) {
      return
    }
    let active = true
    const request = {
      invoiceId: invoice.invoiceId,
      invoiceTotal: invoice.total,
      requestVersion: qrVersion,
    }
    void api
      .vietqr(invoice.invoiceId)
      .then(async (data) => {
        if (!active) return
        if (data.total === invoice.total) {
          setQrImageFailed(false)
          setVietQrState({ ...request, data })
          return
        }
        // Tổng trên server đã thay đổi (ví dụ áp/gỡ mã ở máy khác): tải lại hóa đơn để đồng bộ.
        const detail = await api.invoiceDetail(invoice.invoiceId)
        if (!active) return
        const synced = syncInvoiceFromDetail(invoice, detail)
        if (detail.status !== 'PENDING') {
          syncNonPendingFromEffect(synced)
          return
        }
        if (detail.total === data.total) {
          setQrImageFailed(false)
          setVietQrState({ ...request, invoiceTotal: detail.total, data })
          onInvoiceUpdated(synced)
          return
        }
        if (detail.total !== invoice.total) {
          onInvoiceUpdated(synced)
          return
        }
        setVietQrState({
          ...request,
          error: 'Số tiền VietQR chưa khớp tổng hóa đơn. Vui lòng tải lại QR.',
        })
      })
      .catch((error: unknown) => {
        if (!active) return
        setVietQrState({ ...request, error: posErrorMessage(error) })
        if (axios.isAxiosError(error) && error.response?.status === 422) {
          void reloadAfterQrRejected()
        }
      })
    return () => {
      active = false
    }
  }, [api, currentVietQr, invoice, method, onInvoiceUpdated, promoBusy, qrVersion])

  function handlePromotionPending(pending: boolean) {
    setPromoBusy(pending)
    if (pending) setActionError(undefined)
  }

  function handlePromotionChange(totals: InvoiceDiscountDto) {
    if (totals.invoiceId !== invoice.invoiceId) return
    const itemsById = new Map(totals.items.map((item) => [item.id, item]))
    onInvoiceUpdated({
      ...invoice,
      promotionId: totals.promotionId,
      promotionCode: totals.promotionCode,
      subtotal: totals.subtotal,
      discount: totals.discount,
      total: totals.total,
      items: invoice.items.map((item) => ({
        ...item,
        discountAmount: itemsById.get(item.invoiceItemId)?.discountAmount ?? item.discountAmount,
      })),
    })
  }

  async function handlePay() {
    if (paying || cancelling || promoBusy || bankTransferBlocked || invoice.status !== 'PENDING') {
      return
    }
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
      setPaidAmount(res.amount)
      setSuccessMessage(`Đã thu tiền hóa đơn ${res.invoiceCode}.`)
      onPaidSuccess()
    } catch (error) {
      const status = axios.isAxiosError(error) ? error.response?.status : undefined
      const current = await reloadInvoice()
      if (current === 'PAID') {
        setSuccessMessage(`Hóa đơn ${invoice.invoiceCode} đã được thanh toán.`)
        onPaidSuccess()
        return
      }
      setActionError(posErrorMessage(error))
      setNeedCancelHint(status === 422 && current === 'PENDING')
    } finally {
      setPaying(false)
    }
  }

  async function handleCancel() {
    if (paying || cancelling || promoBusy || invoice.status !== 'PENDING') return
    setCancelling(true)
    setActionError(undefined)
    setNeedCancelHint(false)
    try {
      const res = await api.cancelInvoice(invoice.invoiceId)
      onInvoiceUpdated({ ...invoice, status: res.status })
      setSuccessMessage(`Đã hủy hóa đơn ${res.code}.`)
      onCancelSuccess?.()
    } catch (error) {
      setActionError(posErrorMessage(error))
      setNeedCancelHint(false)
      notifyTerminalStatus(await reloadInvoice())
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
          <PromotionCodeInput
            invoiceId={invoice.invoiceId}
            appliedCode={invoice.promotionCode}
            discount={invoice.discount}
            disabled={paying || cancelling || loadingQr}
            onChange={handlePromotionChange}
            onPendingChange={handlePromotionPending}
            onConflict={async (message) => {
              setActionError(message)
              setNeedCancelHint(false)
              notifyTerminalStatus(await reloadInvoice())
            }}
          />
        </div>
      )}

      {successMessage && (
        <Alert
          type="success"
          showIcon
          title={successMessage}
          description={
            paidAmount !== undefined ? `Số tiền đã thu: ${formatPosVnd(paidAmount)}` : undefined
          }
          style={{ marginBottom: 12 }}
        />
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

      {pdf.error && <Alert type="error" showIcon title={pdf.error} style={{ marginBottom: 12 }} />}

      {invoice.status === 'PENDING' && (
        <Space orientation="vertical" style={{ width: '100%' }} size="middle">
          <div>
            <Typography.Text strong style={{ display: 'block', marginBottom: 6 }}>
              Phương thức thanh toán
            </Typography.Text>
            <Radio.Group
              value={method}
              disabled={paying || cancelling || promoBusy}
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
            <Card
              size="small"
              extra={
                <Button
                  size="small"
                  icon={<ReloadOutlined />}
                  loading={loadingQr}
                  disabled={promoBusy || paying || cancelling}
                  onClick={() => setQrVersion((v) => v + 1)}
                >
                  Tải lại QR
                </Button>
              }
            >
              {loadingQr || promoBusy ? (
                <Spin
                  description={promoBusy ? 'Đang cập nhật tổng tiền…' : 'Đang tạo mã VietQR…'}
                />
              ) : currentVietQr?.error ? (
                <Alert type="error" showIcon title={currentVietQr.error} />
              ) : currentVietQr?.data ? (
                <Space orientation="vertical" style={{ width: '100%' }} size="small">
                  {currentVietQr.data.qrImageUrl && (
                    <img
                      src={currentVietQr.data.qrImageUrl}
                      hidden={qrImageFailed}
                      onError={() => setQrImageFailed(true)}
                      alt={`Mã VietQR ${currentVietQr.data.invoiceCode}`}
                      style={{ maxWidth: 200, width: '100%' }}
                    />
                  )}
                  <Typography.Text>
                    Số tiền CK: <strong>{formatPosVnd(currentVietQr.data.total)}</strong>
                  </Typography.Text>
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
                    disabled={paying || cancelling || promoBusy}
                    onChange={(e) => setTransactionRef(e.target.value)}
                  />
                </Space>
              ) : null}
            </Card>
          )}

          <Space wrap>
            <Button
              type="primary"
              loading={paying}
              disabled={cancelling || promoBusy || bankTransferBlocked}
              onClick={() => void handlePay()}
            >
              Thu tiền
            </Button>
            <Popconfirm
              title="Xác nhận hủy hóa đơn?"
              description="Hóa đơn chờ bị hủy sẽ không trừ tồn kho."
              okText="Xác nhận hủy"
              cancelText="Đóng"
              okButtonProps={{ danger: true }}
              disabled={paying || promoBusy}
              onConfirm={() => void handleCancel()}
            >
              <Button danger loading={cancelling} disabled={paying || promoBusy}>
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
              onClick={() =>
                void pdf.exportPdf(invoice.invoiceId, `hoa-don-${invoice.invoiceCode}.pdf`)
              }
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
