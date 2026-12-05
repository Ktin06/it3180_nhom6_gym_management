import { Alert, Button, Card, Empty, Input, Modal, Pagination, Skeleton, Tabs } from 'antd'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../../../auth/useAuth'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { trainerApiDetailMessage } from '../../trainer/api/trainer-api'
import { membershipChangesApi as api } from '../api/membership-changes-api'
import { FreezeForm } from '../components/FreezeForm'
import { FreezeTable, type FreezeDecision } from '../components/FreezeTable'
import { TransferForm } from '../components/TransferForm'
import { TransferTable } from '../components/TransferTable'
import type {
  ChangeQuery,
  FreezeInput,
  TransferInput,
  TransferRequest,
} from '../types/membership-changes'
import '../membership-changes.css'

export function MembershipChangesPage() {
  const role = useAuth().user?.role
  const counter = role === 'RECEPTIONIST' || role === 'BRANCH_MANAGER'
  const manager = role === 'BRANCH_MANAGER' || role === 'SUPER_ADMIN'
  const [tab, setTab] = useState('freezes')
  const freezes = useRemoteQuery(api.freezes, { page: 0, size: 20 } as ChangeQuery)
  const transfers = useRemoteQuery(api.transfers, { page: 0, size: 20 } as ChangeQuery)
  const [pending, setPending] = useState(false)
  const running = useRef(false)
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string }>()
  const [decision, setDecision] = useState<FreezeDecision>()
  const [created, setCreated] = useState<TransferRequest>()
  const [filter, setFilter] = useState({ status: '', memberId: '', branchId: '' })
  const list = tab === 'freezes' ? freezes : transfers
  const fallbackPage =
    list.data && list.data.totalPages > 0 && list.query.page >= list.data.totalPages
      ? list.data.totalPages - 1
      : undefined
  useEffect(() => {
    if (fallbackPage !== undefined) list.changeQuery({ ...list.query, page: fallbackPage })
  }, [fallbackPage, list])

  async function run(action: () => Promise<unknown>, success: string) {
    if (running.current) return false
    running.current = true
    setPending(true)
    setFeedback(undefined)
    try {
      await action()
      setFeedback({ type: 'success', text: success })
      return true
    } catch (error) {
      setFeedback({ type: 'error', text: trainerApiDetailMessage(error) })
      return false
    } finally {
      freezes.reload()
      transfers.reload()
      running.current = false
      setPending(false)
    }
  }
  function invalid(text: string) {
    setFeedback({ type: 'error', text })
    return Promise.resolve(false)
  }
  function createFreeze(input: FreezeInput) {
    if (
      !Number.isSafeInteger(input.membershipId) ||
      input.membershipId < 1 ||
      !input.fromDate ||
      !input.toDate
    )
      return invalid('Nhập mã gói hợp lệ và đủ khoảng ngày.')
    if (input.toDate < input.fromDate) return invalid('Ngày kết thúc phải từ ngày bắt đầu trở đi.')
    return run(() => api.createFreeze(input), 'Đã gửi yêu cầu bảo lưu.')
  }
  function createTransfer(input: TransferInput) {
    if (
      !Number.isSafeInteger(input.fromMembershipId) ||
      input.fromMembershipId < 1 ||
      !Number.isSafeInteger(input.toMemberId) ||
      input.toMemberId < 1
    )
      return invalid('Nhập mã gói và mã hội viên nhận hợp lệ.')
    setCreated(undefined)
    return run(async () => {
      setCreated(await api.createTransfer(input))
    }, 'Đã tạo chuyển nhượng và hóa đơn phí.')
  }
  function applyFilter() {
    for (const value of [filter.memberId, filter.branchId]) {
      if (value && (!Number.isSafeInteger(Number(value)) || Number(value) < 1)) {
        void invalid('Mã lọc phải là số nguyên dương.')
        return
      }
    }
    const query: ChangeQuery = {
      page: 0,
      size: 20,
      status: filter.status || undefined,
      memberId: Number(filter.memberId) || undefined,
      branchId: role === 'SUPER_ADMIN' ? Number(filter.branchId) || undefined : undefined,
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
    <section className="membership-change-page">
      <h2>Bảo lưu và chuyển nhượng</h2>
      <Tabs
        activeKey={tab}
        onChange={(value) => {
          setTab(value)
          setDecision(undefined)
          setFilter({ status: '', memberId: '', branchId: '' })
          freezes.changeQuery({ page: 0, size: 20 })
          transfers.changeQuery({ page: 0, size: 20 })
        }}
        items={[
          { key: 'freezes', label: 'Bảo lưu', disabled: pending },
          { key: 'transfers', label: 'Chuyển nhượng', disabled: pending },
        ]}
      />
      {feedback && !decision && <Alert type={feedback.type} title={feedback.text} showIcon />}
      {counter && (
        <Card>
          {tab === 'freezes' ? (
            <FreezeForm pending={pending} onSubmit={createFreeze} />
          ) : (
            <TransferForm pending={pending} onSubmit={createTransfer} />
          )}
        </Card>
      )}
      {counter && tab === 'transfers' && created?.invoiceId != null && (
        <Alert
          type="success"
          title={`Phí chuyển nhượng ${created.fee.toLocaleString('vi-VN')} đ`}
          action={<Link to={`/hoa-don/${created.invoiceId}`}>Thu tiền {created.invoiceCode}</Link>}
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
            <label>
              Lọc mã hội viên
              <Input
                type="number"
                min={1}
                value={filter.memberId}
                onChange={(event) => setFilter({ ...filter, memberId: event.target.value })}
              />
            </label>
          )}
          {role === 'SUPER_ADMIN' && (
            <label>
              Lọc mã chi nhánh
              <Input
                type="number"
                min={1}
                value={filter.branchId}
                onChange={(event) => setFilter({ ...filter, branchId: event.target.value })}
              />
            </label>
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
          onDecide={(next) => {
            setFeedback(undefined)
            setDecision(next)
          }}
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
            (await run(
              () => api.decide(decision.row.id, decision.action),
              'Đã cập nhật yêu cầu bảo lưu.',
            ))
          )
            setDecision(undefined)
        }}
      >
        <p>
          {decision?.row.memberName} · {decision?.row.packageName}
        </p>
        <p>Thao tác cập nhật thời hạn gói theo kết quả xử lý của hệ thống.</p>
        {feedback?.type === 'error' && <Alert type="error" title={feedback.text} showIcon />}
      </Modal>
    </section>
  )
}
