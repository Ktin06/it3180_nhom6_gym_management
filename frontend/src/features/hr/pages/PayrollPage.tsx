import { Button, Modal, Select, Typography } from 'antd'
import { isAxiosError } from 'axios'
import { useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { RequireSingleBranch } from '../../../components/RequireSingleBranch'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { ClassQueryState } from '../../classes/ClassCalendar'
import '../../classes/class-calendar.css'
import { rowState, useClassActions, useStampedList } from '../../classes/class-actions'
import { ClassNotices } from '../../classes/components/ClassNotices'
import '../hr.css'
import { hrApi } from '../api/hr-api'
import { PayrollTable } from '../components/PayrollTable'
import { endedMonths, monthLabel } from '../hr-format'
import type { PayrollQuery, PayrollSheet, PayrollStatus } from '../types/hr'

const loadSheet = (query: PayrollQuery) => hrApi.payroll(query)

type PayrollAction = 'calculate' | 'confirm' | 'mark-paid'

/** Yêu cầu không có câu trả lời dứt khoát: mất kết nối hoặc máy chủ lỗi, nên có thể nó đã được ghi. */
const unanswered = (cause: unknown) =>
  isAxiosError(cause) && (!cause.response || cause.response.status >= 500)

const idsWith = (sheet: PayrollSheet | undefined, status: PayrollStatus) =>
  sheet?.rows.filter((item) => item.status === status).map(({ payrollId }) => payrollId) ?? []

/** Mọi dòng trong `ids` đã sang trạng thái khác `from`. */
const movedFrom = (ids: number[], from: PayrollStatus) => (sheet: PayrollSheet) =>
  ids.every((id) => sheet.rows.some((item) => item.payrollId === id && item.status !== from))

/**
 * Bảng lương của một tháng ở một chi nhánh. Đổi tháng hay chi nhánh thì phần này được dựng lại, nên hộp xác nhận đang
 * mở không chuyển sang bảng khác.
 */
function PayrollSheetPanel({ month, branchId, canManage }: PayrollQuery & { canManage: boolean }) {
  const { actions, ledger, busy } = useClassActions('payrolls')
  const list = useStampedList(loadSheet, { month, branchId }, ledger.revision)
  // Bảng máy chủ trả về cùng thao tác được hiện ngay, kể cả khi lần tải lại sau đó lỗi.
  const [answered, setAnswered] = useState<{ revision: number; data: PayrollSheet }>()
  const latest = answered && answered.revision > (list.shown?.revision ?? 0) ? answered : list.shown
  const sheet = latest?.data
  const [confirming, setConfirming] = useState(false)
  // Trong sổ thao tác, mỗi tháng lương là một dòng.
  const row = Number(month.replace('-', ''))
  const { sending, locked } = rowState(ledger, row, latest?.revision ?? ledger.revision)
  const blocked = busy || locked
  const name = `tháng ${monthLabel(month)}`
  const draftIds = idsWith(sheet, 'DRAFT')
  const hasDraft = draftIds.length > 0
  // Nhân viên được tính thêm sau khi chốt làm bảng vừa có dòng nháp vừa có dòng chờ trả.
  const unpaidIds = idsWith(sheet, 'CONFIRMED')
  const hasUnpaid = unpaidIds.length > 0

  /** `done` cho biết việc đã được ghi hay chưa, để đối chiếu khi yêu cầu không có câu trả lời. */
  const send = async (
    request: () => Promise<PayrollSheet>,
    done?: (sheet: PayrollSheet) => boolean,
  ) => {
    let data: PayrollSheet
    try {
      data = await request()
    } catch (cause) {
      if (!done || !unanswered(cause)) throw cause
      const saved = await loadSheet({ month, branchId }).catch(() => {
        throw new Error('Mất kết nối nên chưa rõ kết quả. Tải lại bảng để kiểm tra.')
      })
      if (!done(saved)) throw cause
      data = saved
    }
    setAnswered({ revision: actions.getSnapshot().revision + 1, data })
  }

  const run = (what: PayrollAction, title: string, action: () => Promise<void>, success: string) =>
    void actions.run({ row, what, title: `Lượt ${title} ${name}`, action, success })
  const buttonState = (what: PayrollAction) => ({
    loading: sending === what,
    disabled: blocked && sending !== what,
  })

  return (
    <div className="class-calendar-page hr-page">
      <ClassNotices actions={actions} ledger={ledger} />
      {canManage && sheet && (
        <div className="hr-action-bar">
          <Button
            {...buttonState('calculate')}
            onClick={() =>
              run(
                'calculate',
                'tính lương',
                () => send(() => hrApi.calculatePayroll(month)),
                'Đã tính lương.',
              )
            }
          >
            Tính lương
          </Button>
          {hasDraft && (
            <Button type="primary" {...buttonState('confirm')} onClick={() => setConfirming(true)}>
              Chốt bảng lương
            </Button>
          )}
          {/* Hộp thoại giữ tiêu điểm bàn phím bên trong, nên phím Tab không sang được nút trả lương. */}
          <Modal
            title={`Chốt bảng lương ${name}?`}
            open={confirming && hasDraft}
            okText="Xác nhận chốt"
            cancelText="Không"
            okButtonProps={{ disabled: blocked }}
            cancelButtonProps={{ autoFocus: true }}
            destroyOnHidden
            onCancel={() => setConfirming(false)}
            onOk={() => {
              setConfirming(false)
              run(
                'confirm',
                'chốt bảng lương',
                () => send(() => hrApi.confirmPayroll(month), movedFrom(draftIds, 'DRAFT')),
                'Đã chốt bảng lương.',
              )
            }}
          >
            Hệ thống tính lại lần cuối rồi khóa số, không quay lại bản nháp được.
          </Modal>
          {hasUnpaid && (
            <Button
              {...buttonState('mark-paid')}
              onClick={() =>
                run(
                  'mark-paid',
                  'đánh dấu đã trả lương',
                  () =>
                    send(
                      () => hrApi.markPayrollPaid(month, unpaidIds),
                      movedFrom(unpaidIds, 'CONFIRMED'),
                    ),
                  'Đã đánh dấu đã trả.',
                )
              }
            >
              Đánh dấu đã trả
            </Button>
          )}
        </div>
      )}
      {canManage && sheet && sheet.rows.length > 0 && !hasDraft && (
        <Typography.Text type="secondary">
          Tính lương lần nữa không đổi số của các dòng đã chốt.
        </Typography.Text>
      )}
      <ClassQueryState
        {...list}
        empty={sheet?.rows.length === 0}
        emptyLabel={`Chưa tính lương ${name}.`}
      />
      {sheet && sheet.rows.length > 0 && <PayrollTable rows={sheet.rows} totals={sheet.totals} />}
    </div>
  )
}

/** Giữ tháng đang chọn, kể cả khi chủ chuỗi đổi chi nhánh. */
function PayrollByMonth({ branchId, canManage }: { branchId?: number; canManage: boolean }) {
  const [months, setMonths] = useState(endedMonths)
  const [month, setMonth] = useState(months[0])
  return (
    <>
      <div className="class-calendar-field">
        <label htmlFor="payroll-month">Tháng</label>
        <Select
          id="payroll-month"
          size="large"
          showSearch={{ optionFilterProp: 'label' }}
          value={month}
          onChange={setMonth}
          // Trang để mở qua đầu tháng vẫn chọn được tháng vừa kết thúc.
          onOpenChange={() => setMonths(endedMonths())}
          options={months.map((value) => ({ value, label: monthLabel(value) }))}
        />
      </div>
      <PayrollSheetPanel
        key={`${branchId}-${month}`}
        month={month}
        branchId={branchId}
        canManage={canManage}
      />
    </>
  )
}

export function PayrollPage() {
  const owner = useAuth().user?.role === 'SUPER_ADMIN'
  const { branchId } = useSelectedBranch()
  return (
    <section className="class-calendar-page hr-page" aria-labelledby="hr-payroll-heading">
      <header>
        <Typography.Title level={2} id="hr-payroll-heading">
          Bảng lương tháng
        </Typography.Title>
        <Typography.Text type="secondary">Giờ Việt Nam</Typography.Text>
      </header>
      {owner ? (
        <RequireSingleBranch>
          <PayrollByMonth branchId={branchId ?? undefined} canManage={false} />
        </RequireSingleBranch>
      ) : (
        <PayrollByMonth canManage />
      )}
    </section>
  )
}
