import { Alert, Button, Popconfirm, Select } from 'antd'
import { useState } from 'react'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { addIsoDays } from '../../trainer/trainer-time'
import { ClassQueryState } from '../../classes/ClassCalendar'
import {
  besideTrigger,
  rowState,
  useClassActions,
  useStampedList,
  type RowKey,
} from '../../classes/class-actions'
import { classNow, useClassClock } from '../../classes/class-time'
import { ClassNotices } from '../../classes/components/ClassNotices'
import { hrApi } from '../api/hr-api'
import { formError } from '../hr-actions'
import { currentWeekStart, shiftName } from '../hr-format'
import type { AttendanceInput, Shift, ShiftInput, ShiftListQuery } from '../types/hr'
import { AttendanceModal } from './AttendanceModal'
import { ShiftFormModal } from './ShiftFormModal'
import { ShiftWeekTable } from './ShiftWeekTable'
import { WeekNavigator } from './WeekNavigator'

const loadShifts = (query: ShiftListQuery) => hrApi.shifts(query)
const loadStaff = (branchId: number | undefined) => hrApi.staff(branchId)

const weekQuery = (
  weekStart: string,
  staffId: number | undefined,
  branchId: number | undefined,
): ShiftListQuery => ({ from: weekStart, to: addIsoDays(weekStart, 6), staffId, branchId })

/** Form đang mở; `openedAt` là mốc sổ thao tác lúc mở, để chỉ hiện lỗi của chính lần mở này. */
type OpenForm = { openedAt: number } & (
  { kind: 'shift'; shift?: Shift } | { kind: 'attendance'; shift: Shift }
)

export function ShiftTab({ branchId, canManage }: { branchId?: number; canManage: boolean }) {
  const { actions, ledger, busy } = useClassActions('shifts')
  const list = useStampedList(
    loadShifts,
    weekQuery(currentWeekStart(), undefined, branchId),
    ledger.revision,
  )
  const staff = useRemoteQuery(loadStaff, branchId)
  const now = useClassClock()
  const [form, setForm] = useState<OpenForm | null>(null)
  const members = staff.data?.staff ?? []
  // Chưa có danh sách nào thì không có gì để coi là cũ.
  const state = (row: RowKey) => rowState(ledger, row, list.shown?.revision ?? ledger.revision)
  const creating = state('new')

  // Ca tải trước giờ bắt đầu mà nay đã tới giờ thì coi như đã bắt đầu.
  const live = (shift: Shift): Shift => {
    if (shift.started || Date.parse(shift.startAt) > now.getTime()) return shift
    const { attendance } = shift
    return {
      ...shift,
      started: true,
      attendance:
        attendance.status === 'NOT_STARTED' ? { ...attendance, status: 'ON_TIME' } : attendance,
    }
  }
  const shifts = list.shown?.data.shifts
    .filter((shift) => state(shift.id).becomes !== 'DELETED')
    .map(live)

  const open = (next: { kind: 'shift'; shift?: Shift } | { kind: 'attendance'; shift: Shift }) =>
    setForm({ ...next, openedAt: ledger.revision })
  const closeIfStill = (target: OpenForm) => setForm((shown) => (shown === target ? null : shown))

  async function saveShift(input: ShiftInput) {
    const target = form
    if (target?.kind !== 'shift') return
    const id = target.shift?.id
    const name =
      members.find((member) => member.id === input.staffId)?.fullName ??
      target.shift?.staffName ??
      ''
    const saved = await actions.run({
      row: id ?? 'new',
      what: 'save',
      title: `Lượt ${id === undefined ? 'xếp' : 'sửa'} ca ${shiftName(name, input)}`,
      action: async () => {
        if (id === undefined) await hrApi.createShift(input)
        else await hrApi.updateShift(id, input)
      },
      success: id === undefined ? 'Đã xếp ca.' : 'Đã lưu ca.',
    })
    // Chỉ đóng form vừa lưu; form khác mở trong lúc chờ vẫn giữ nguyên.
    if (saved) closeIfStill(target)
  }

  async function saveAttendance(input: AttendanceInput) {
    const target = form
    if (target?.kind !== 'attendance') return
    const { shift } = target
    const saved = await actions.run({
      row: shift.id,
      what: 'attendance',
      title: `Lượt chấm công ${shiftName(shift.staffName, shift)}`,
      action: async () => {
        await hrApi.recordAttendance(shift.id, input)
      },
      success: 'Đã lưu chấm công.',
    })
    if (saved) closeIfStill(target)
  }

  const remove = (shift: Shift) =>
    actions.run({
      row: shift.id,
      what: 'delete',
      title: `Lượt bỏ ca ${shiftName(shift.staffName, shift)}`,
      action: () => hrApi.deleteShift(shift.id),
      success: 'Đã bỏ ca.',
      becomes: 'DELETED',
      refuse: () =>
        Date.parse(shift.startAt) <= classNow().getTime()
          ? 'Ca đã bắt đầu, không sửa hoặc bỏ được.'
          : undefined,
    })

  function shiftActions(shift: Shift) {
    const { sending, locked } = state(shift.id)
    if (shift.started)
      return (
        <Button
          loading={sending === 'attendance'}
          disabled={locked && sending !== 'attendance'}
          onClick={() => open({ kind: 'attendance', shift })}
        >
          Chấm công
        </Button>
      )
    return (
      <>
        <Button
          loading={sending === 'save'}
          disabled={!staff.data || (locked && sending !== 'save')}
          onClick={() => open({ kind: 'shift', shift })}
        >
          Sửa
        </Button>
        <Popconfirm
          title="Bỏ ca này?"
          description={shiftName(shift.staffName, shift)}
          okText="Xác nhận bỏ ca"
          cancelText="Không"
          getPopupContainer={besideTrigger}
          disabled={busy || locked}
          onConfirm={() => {
            // Không trả promise: hộp thoại đóng ngay, nút Bỏ ca quay cho tới khi có kết quả.
            void remove(shift)
          }}
        >
          <Button
            danger
            loading={sending === 'delete'}
            disabled={(busy || locked) && sending !== 'delete'}
          >
            Bỏ ca
          </Button>
        </Popconfirm>
      </>
    )
  }

  // Form theo bản mới nhất của ca trong lịch; ca không còn trong lịch đang xem thì dùng bản lúc mở.
  const latest = form?.shift && (shifts?.find(({ id }) => id === form.shift?.id) ?? form.shift)
  const formRow = form?.shift?.id ?? 'new'
  const formState = form && {
    saving: state(formRow).sending !== undefined,
    blocked: busy || state(formRow).locked,
    serverError: formError(ledger, formRow, form.openedAt),
    onClose: () => setForm(null),
  }

  return (
    <div className="class-calendar-page hr-page">
      <ClassNotices actions={actions} ledger={ledger} />
      {Boolean(staff.error) && (
        <Alert
          type="warning"
          title="Chưa tải được danh sách nhân viên."
          action={<Button onClick={staff.reload}>Thử lại</Button>}
        />
      )}
      <div className="class-calendar-filters">
        <WeekNavigator
          weekStart={list.query.from}
          onChange={(weekStart) =>
            list.changeQuery(weekQuery(weekStart, list.query.staffId, branchId))
          }
        />
        <div className="class-calendar-field">
          <label htmlFor="shift-filter-staff">Lọc theo nhân viên</label>
          <Select
            id="shift-filter-staff"
            size="large"
            allowClear
            placeholder="Tất cả nhân viên"
            value={list.query.staffId}
            options={members.map((member) => ({ value: member.id, label: member.fullName }))}
            onChange={(staffId?: number) =>
              list.changeQuery(weekQuery(list.query.from, staffId, branchId))
            }
          />
        </div>
        {canManage && (
          <Button
            type="primary"
            size="large"
            loading={creating.sending !== undefined}
            disabled={!staff.data || (creating.locked && creating.sending === undefined)}
            onClick={() => open({ kind: 'shift' })}
          >
            Xếp ca
          </Button>
        )}
      </div>
      <ClassQueryState {...list} empty={false} emptyLabel="" />
      {shifts && (
        <ShiftWeekTable
          weekStart={list.query.from}
          shifts={shifts}
          showStaff
          actions={canManage ? shiftActions : undefined}
        />
      )}
      {form?.kind === 'shift' && formState && (
        <ShiftFormModal
          key={formRow}
          shift={latest}
          staff={members}
          {...formState}
          onSubmit={(input) => void saveShift(input)}
        />
      )}
      {form?.kind === 'attendance' && latest && formState && (
        <AttendanceModal
          key={formRow}
          shift={latest}
          {...formState}
          onSubmit={(input) => void saveAttendance(input)}
        />
      )}
    </div>
  )
}
