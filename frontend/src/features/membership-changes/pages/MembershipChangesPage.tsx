import { Alert, Button, Card, Empty, Modal, Pagination, Skeleton, Tabs } from 'antd'
import { useEffect, useEffectEvent, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../../auth/useAuth'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { useRemoteQuery } from '../../../services/use-remote-query'
import type { MemberSummary } from '../../members/types/member'
import type { HeldMembership } from '../../packages/types/sale'
import { trainerApiDetailMessage } from '../../trainer/api/trainer-api'
import { formatVnDate } from '../../trainer/trainer-time'
import { membershipChangesApi as api } from '../api/membership-changes-api'
import { FreezeForm } from '../components/FreezeForm'
import { FreezeTable, type FreezeDecision } from '../components/FreezeTable'
import { MemberPicker } from '../components/MemberPicker'
import { TransferForm } from '../components/TransferForm'
import { TransferTable } from '../components/TransferTable'
import { membershipLabel } from '../labels'
import { useMembershipChangeActions } from '../membership-change-actions'
import type { ChangeQuery, FreezeInput } from '../types/membership-changes'
import '../membership-changes.css'

const decisionKey = ({ row, action }: FreezeDecision) => `${row.id}:${action}`

function decisionDescription({ action, row }: FreezeDecision) {
  switch (action) {
    case 'approve':
      return 'Cộng số ngày bảo lưu vào thời hạn gói.'
    case 'reject':
      return 'Yêu cầu sẽ chuyển sang trạng thái Đã từ chối.'
    case 'cancel':
      return row.status === 'PENDING'
        ? 'Yêu cầu đang chờ sẽ chuyển sang trạng thái Đã hủy.'
        : 'Kết thúc bảo lưu sớm và điều chỉnh thời hạn gói theo số ngày chưa dùng.'
  }
}

/**
 * Chủ chuỗi xem theo chi nhánh đang chọn trên thanh trên, "Toàn chuỗi" thì không gửi `branchId` (BR-F18-14,
 * AC-F15.6.1-01). Đổi chi nhánh thì dựng lại danh sách từ trang đầu. Nhân viên chi nhánh không gửi `branchId`: API
 * luôn trả chi nhánh của họ.
 */
export function MembershipChangesPage() {
  const owner = useAuth().user?.role === 'SUPER_ADMIN'
  const { branchId: selected, loading } = useSelectedBranch()
  const branchId = owner ? (selected ?? undefined) : undefined
  return (
    <section className="membership-change-page">
      <h2>Bảo lưu và chuyển nhượng</h2>
      {owner && loading ? (
        <Skeleton active />
      ) : (
        <MembershipChanges key={branchId ?? 'all'} branchId={branchId} />
      )}
    </section>
  )
}

function MembershipChanges({ branchId }: { branchId?: number }) {
  const role = useAuth().user?.role
  const counter = role === 'RECEPTIONIST' || role === 'BRANCH_MANAGER'
  const manager = role === 'BRANCH_MANAGER' || role === 'SUPER_ADMIN'
  const [firstPage] = useState<ChangeQuery>(() => ({ page: 0, size: 20, branchId }))
  const [tab, setTab] = useState('freezes')
  const freezes = useRemoteQuery(api.freezes, firstPage)
  const transfers = useRemoteQuery(api.transfers, firstPage)
  const { actions, pending, feedback, receipt, revision } = useMembershipChangeActions()
  const previousRevision = useRef(revision)
  const reloadLists = useEffectEvent(() => {
    freezes.reload()
    transfers.reload()
  })
  useEffect(() => {
    if (revision === previousRevision.current) return
    previousRevision.current = revision
    reloadLists()
  }, [revision])

  const [decision, setDecision] = useState<FreezeDecision>()
  const [filter, setFilter] = useState<{ status: string; member?: MemberSummary }>({
    status: '',
  })
  const decisionError =
    decision && feedback?.type === 'error' && feedback.decisionKey === decisionKey(decision)
      ? feedback.text
      : undefined
  const list = tab === 'freezes' ? freezes : transfers
  const fallbackPage =
    list.data && list.data.totalPages > 0 && list.query.page >= list.data.totalPages
      ? list.data.totalPages - 1
      : undefined
  useEffect(() => {
    if (fallbackPage !== undefined) list.changeQuery({ ...list.query, page: fallbackPage })
  }, [fallbackPage, list])

  async function createFreeze(input: FreezeInput) {
    const error =
      !input.fromDate || !input.toDate
        ? 'Nhập đủ khoảng ngày bảo lưu.'
        : input.toDate < input.fromDate
          ? 'Ngày kết thúc phải từ ngày bắt đầu trở đi.'
          : undefined
    if (error) {
      actions.showError(error)
      return false
    }
    return actions.run(async () => {
      await api.createFreeze(input)
    }, 'Đã gửi yêu cầu bảo lưu.')
  }
  function createTransfer(membership: HeldMembership, recipient: MemberSummary) {
    return actions.run(
      async () => ({
        transfer: await api.createTransfer({
          fromMembershipId: membership.id,
          toMemberId: recipient.id,
        }),
        memberCode: recipient.memberCode,
        packageLabel: membershipLabel(membership),
      }),
      'Đã tạo chuyển nhượng và hóa đơn phí.',
      { transfer: true },
    )
  }
  function applyFilter() {
    const query: ChangeQuery = {
      ...firstPage,
      status: filter.status || undefined,
      memberId: tab === 'freezes' ? filter.member?.id : undefined,
    }
    if (tab === 'freezes') freezes.changeQuery(query)
    else transfers.changeQuery(query)
  }
  const statuses =
    tab === 'freezes'
      ? [
          ['PENDING', 'Chờ duyệt'],
          ['APPROVED', 'Đã duyệt'],
          ['REJECTED', 'Đã từ chối'],
          ['CANCELLED', 'Đã hủy'],
        ]
      : [
          ['PENDING', 'Chờ thu phí'],
          ['COMPLETED', 'Đã hoàn tất'],
          ['CANCELLED', 'Đã hủy'],
        ]
  return (
    <>
      <Tabs
        activeKey={tab}
        onChange={(value) => {
          setTab(value)
          setDecision(undefined)
          setFilter({ status: '' })
          freezes.changeQuery(firstPage)
          transfers.changeQuery(firstPage)
        }}
        items={[
          { key: 'freezes', label: 'Bảo lưu', disabled: pending },
          { key: 'transfers', label: 'Chuyển nhượng', disabled: pending },
        ]}
      />
      {feedback && !decisionError && <Alert type={feedback.type} title={feedback.text} showIcon />}
      {counter && (
        <Card>
          {tab === 'freezes' ? (
            <FreezeForm pending={pending} onSubmit={createFreeze} />
          ) : (
            <TransferForm pending={pending} onSubmit={createTransfer} />
          )}
        </Card>
      )}
      {counter && receipt && (
        <Alert
          className="membership-change-receipt"
          type="success"
          title={`Phí chuyển nhượng ${receipt.transfer.fee.toLocaleString('vi-VN')} đ`}
          description={
            <p>
              Người nhận {receipt.transfer.toMemberName} ({receipt.memberCode}) ·{' '}
              {receipt.packageLabel}
            </p>
          }
          action={
            receipt.transfer.invoiceId != null && (
              <Link to={`/hoa-don/${receipt.transfer.invoiceId}`}>
                Thu tiền {receipt.transfer.invoiceCode}
              </Link>
            )
          }
        />
      )}
      <form
        onSubmit={(event) => {
          event.preventDefault()
          applyFilter()
        }}
        className="membership-change-fields"
      >
        <fieldset disabled={pending} className="membership-change-fields">
          <label>
            Trạng thái
            <select
              value={filter.status}
              onChange={(event) => setFilter({ ...filter, status: event.target.value })}
            >
              <option value="">Tất cả</option>
              {statuses.map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          {tab === 'freezes' && (
            <MemberPicker
              label="Hội viên để lọc"
              value={filter.member}
              disabled={pending}
              onChange={(member) => setFilter({ ...filter, member })}
            />
          )}
          <Button htmlType="submit">Lọc</Button>
          <Button onClick={list.reload}>Tải lại</Button>
        </fieldset>
      </form>
      {list.loading && <Skeleton active />}
      {Boolean(list.error) && (
        <Alert
          type="error"
          title={trainerApiDetailMessage(list.error)}
          action={<Button onClick={list.reload}>Thử lại</Button>}
        />
      )}
      {list.data?.content.length === 0 && <Empty description="Không có yêu cầu phù hợp." />}
      {tab === 'freezes' && freezes.data && (
        <FreezeTable
          rows={freezes.data.content}
          manager={manager}
          pending={pending}
          onDecide={setDecision}
        />
      )}
      {tab === 'transfers' && transfers.data && (
        <TransferTable rows={transfers.data.content} counter={counter} />
      )}
      {list.data && list.data.totalPages > 1 && (
        <Pagination
          current={list.query.page + 1}
          disabled={pending}
          pageSize={20}
          total={list.data.totalElements}
          showSizeChanger={false}
          onChange={(page) => {
            if (tab === 'freezes') freezes.changeQuery({ ...freezes.query, page: page - 1 })
            else transfers.changeQuery({ ...transfers.query, page: page - 1 })
          }}
        />
      )}
      <Modal
        open={Boolean(decision)}
        title={decision?.title}
        okText="Xác nhận"
        cancelText="Quay lại"
        confirmLoading={pending}
        cancelButtonProps={{ disabled: pending }}
        closable={!pending}
        mask={{ closable: !pending }}
        onCancel={() => setDecision(undefined)}
        onOk={async () => {
          if (
            decision &&
            (await actions.run(
              () => api.decide(decision.row.id, decision.action),
              'Đã cập nhật yêu cầu bảo lưu.',
              { decisionKey: decisionKey(decision) },
            ))
          )
            setDecision(undefined)
        }}
      >
        <p>
          {decision?.row.memberName} · {decision?.row.packageName}
        </p>
        {decision && (
          <>
            <p>
              {formatVnDate(decision.row.fromDate)} – {formatVnDate(decision.row.toDate)}
            </p>
            <p>{decisionDescription(decision)}</p>
          </>
        )}
        {decisionError && <Alert type="error" title={decisionError} showIcon />}
      </Modal>
    </>
  )
}
