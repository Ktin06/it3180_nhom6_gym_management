import { Alert, Button, Modal, Skeleton } from 'antd'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { errorMessage } from '../../../services/api-error'
import { branchesApi } from '../api/branches-api'
import type { Branch, BranchOpenItems } from '../types/branch'

const openItemsLabels = {
  activeStaff: 'Nhân viên đang hoạt động',
  openMemberships: 'Gói hội viên còn hiệu lực hoặc đang chờ',
  upcomingClassSessions: 'Buổi lớp sắp tới',
  upcomingPtSessions: 'Buổi PT sắp tới',
  pendingInvoices: 'Hóa đơn chờ thanh toán',
} satisfies Record<Exclude<keyof BranchOpenItems, 'branchId'>, string>

export function DeactivateBranchDialog({
  branch,
  pending,
  error,
  onClose,
  onConfirm,
}: {
  branch: Branch
  pending: boolean
  error?: string
  onClose: () => void
  onConfirm: () => void
}) {
  const stats = useRemoteQuery(branchesApi.openItems, branch.id)
  const keys = Object.keys(openItemsLabels) as (keyof typeof openItemsLabels)[]
  const hasOpenItems = stats.data ? keys.some((key) => (stats.data?.[key] ?? 0) > 0) : false
  return (
    <Modal
      open
      title={`Ngừng chi nhánh ${branch.code}`}
      okText="Xác nhận ngừng"
      cancelText="Hủy"
      onOk={onConfirm}
      onCancel={onClose}
      confirmLoading={pending}
      okButtonProps={{ danger: true, disabled: !stats.data }}
      cancelButtonProps={{ disabled: pending }}
      closable={!pending}
      keyboard={!pending}
      mask={{ closable: !pending }}
    >
      {stats.loading && <Skeleton active />}
      {Boolean(stats.error) && (
        <Alert
          type="error"
          showIcon
          title={errorMessage(stats.error)}
          action={<Button onClick={stats.reload}>Thử lại</Button>}
        />
      )}
      {hasOpenItems && (
        <dl className="branch-open-items">
          {keys.map((key) => (
            <div key={key}>
              <dt>{openItemsLabels[key]}</dt>
              <dd>{stats.data?.[key]}</dd>
            </div>
          ))}
        </dl>
      )}
      <Alert
        type="warning"
        showIcon
        title="Chi nhánh sẽ dừng check-in, bán hàng, thu tiền và nhận đặt lớp mới."
        description="Gói, lịch và hóa đơn hiện có giữ trạng thái. Tác vụ nền vẫn chạy. Chủ chuỗi vẫn xem được dữ liệu của chi nhánh và có thể mở lại."
      />
      {error && <Alert type="error" showIcon title={error} />}
    </Modal>
  )
}
