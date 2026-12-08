import { useState } from 'react'
import { ClassQueryState } from '../../classes/ClassCalendar'
import { rowState, useClassActions, useStampedList } from '../../classes/class-actions'
import { ClassNotices } from '../../classes/components/ClassNotices'
import { hrApi } from '../api/hr-api'
import { formError } from '../hr-actions'
import type { SalaryInput, StaffMember } from '../types/hr'
import { SalaryFormModal } from './SalaryFormModal'
import { StaffSalaryTable } from './StaffSalaryTable'

const loadStaff = (branchId: number | undefined) => hrApi.staff(branchId)

export function StaffTab({ branchId }: { branchId?: number }) {
  const { actions, ledger, busy } = useClassActions('salaries')
  const list = useStampedList(loadStaff, branchId, ledger.revision)
  const [editing, setEditing] = useState<{ member: StaffMember; openedAt: number } | null>(null)
  const staff = list.shown?.data.staff
  const state = (id: number) => rowState(ledger, id, list.shown?.revision ?? ledger.revision)

  async function save(input: SalaryInput) {
    const target = editing
    if (!target) return
    const { id, fullName } = target.member
    const saved = await actions.run({
      row: id,
      what: 'salary',
      title: `Lượt sửa lương ${fullName}`,
      action: async () => {
        await hrApi.updateSalary(id, input)
      },
      success: 'Đã lưu lương.',
    })
    if (saved) setEditing((shown) => (shown === target ? null : shown))
  }

  const latest = editing && (staff?.find(({ id }) => id === editing.member.id) ?? editing.member)

  return (
    <div className="class-calendar-page hr-page">
      <ClassNotices actions={actions} ledger={ledger} />
      <ClassQueryState
        {...list}
        empty={staff?.length === 0}
        emptyLabel="Chi nhánh chưa có nhân viên."
      />
      {staff && staff.length > 0 && (
        <StaffSalaryTable
          staff={staff}
          state={state}
          onEdit={(member) => setEditing({ member, openedAt: ledger.revision })}
        />
      )}
      {editing && latest && (
        <SalaryFormModal
          key={latest.id}
          member={latest}
          saving={state(latest.id).sending !== undefined}
          blocked={busy || state(latest.id).locked}
          serverError={formError(ledger, latest.id, editing.openedAt)}
          onSubmit={(input) => void save(input)}
          onClose={() => setEditing(null)}
        />
      )}
    </div>
  )
}
