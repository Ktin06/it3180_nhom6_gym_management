import { Button, Popconfirm, Select, Typography } from 'antd'
import { useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { ClassQueryState } from '../../classes/ClassCalendar'
import '../../classes/class-calendar.css'
import {
  besideTrigger,
  rowState,
  useClassActions,
  useStampedList,
} from '../../classes/class-actions'
import { ClassNotices } from '../../classes/components/ClassNotices'
import '../hr.css'
import { hrApi } from '../api/hr-api'
import { OwnerBranch } from '../components/OwnerBranch'
import { PayrollTable } from '../components/PayrollTable'
import { endedMonths, monthLabel } from '../hr-format'
import type { PayrollQuery } from '../types/hr'

const loadSheet = (query: PayrollQuery) => hrApi.payroll(query)

type PayrollAction = 'calculate' | 'confirm' | 'mark-paid'

/**
 * Bảng lương của một tháng ở một chi nhánh. Đổi tháng hay chi nhánh thì phần này được dựng lại, nên hộp xác nhận đang
 * mở không chuyển sang bảng khác.
 */
function PayrollSheetPanel({ month, branchId, canManage }: PayrollQuery & { canManage: boolean }) {
  const { actions, ledger, busy } = useClassActions('payrolls')
  const list = useStampedList(loadSheet, { month, branchId }, ledger.revision)
  const sheet = list.shown?.data
  // Trong sổ thao tác, mỗi tháng lương là một dòng.
  const row = Number(month.replace('-', ''))
  const { sending, locked } = rowState(ledger, row, list.shown?.revision ?? ledger.revision)
  const blocked = busy || locked
  const name = `tháng ${monthLabel(month)}`
  const hasDraft = sheet?.rows.some(({ status }) => status === 'DRAFT')
  // Nhân viên được tính thêm sau khi chốt làm bảng vừa có dòng nháp vừa có dòng chờ trả.
  const hasUnpaid = sheet?.rows.some(({ status }) => status === 'CONFIRMED')

  const run = (
    what: PayrollAction,
    title: string,
    action: () => Promise<unknown>,
    success: string,
  ) =>
    void actions.run({
      row,
      what,
      title: `Lượt ${title} ${name}`,
      action: async () => {
        await action()
      },
      success,
    })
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
              run('calculate', 'tính lương', () => hrApi.calculatePayroll(month), 'Đã tính lương.')
            }
          >
            Tính lương
          </Button>
          {hasDraft && (
            <Popconfirm
              title={`Chốt bảng lương ${name}?`}
              description="Hệ thống tính lại lần cuối rồi khóa số, không quay lại bản nháp được."
              okText="Xác nhận chốt"
              cancelText="Không"
              getPopupContainer={besideTrigger}
              disabled={blocked}
              onConfirm={() =>
                run(
                  'confirm',
                  'chốt bảng lương',
                  () => hrApi.confirmPayroll(month),
                  'Đã chốt bảng lương.',
                )
              }
            >
              <Button type="primary" {...buttonState('confirm')}>
                Chốt bảng lương
              </Button>
            </Popconfirm>
          )}
          {hasUnpaid && (
            <Button
              {...buttonState('mark-paid')}
              onClick={() =>
                run(
                  'mark-paid',
                  'đánh dấu đã trả lương',
                  () => hrApi.markPayrollPaid(month),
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
  const [months] = useState(endedMonths)
  const [month, setMonth] = useState(months[0])
  return (
    <>
      <div className="class-calendar-field">
        <label htmlFor="payroll-month">Tháng</label>
        <Select
          id="payroll-month"
          size="large"
          value={month}
          onChange={setMonth}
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
  return (
    <section className="class-calendar-page hr-page" aria-labelledby="hr-payroll-heading">
      <header>
        <Typography.Title level={2} id="hr-payroll-heading">
          Bảng lương tháng
        </Typography.Title>
        <Typography.Text type="secondary">Giờ Việt Nam</Typography.Text>
      </header>
      {owner ? (
        <OwnerBranch>
          {(branchId) => <PayrollByMonth branchId={branchId} canManage={false} />}
        </OwnerBranch>
      ) : (
        <PayrollByMonth canManage />
      )}
    </section>
  )
}
