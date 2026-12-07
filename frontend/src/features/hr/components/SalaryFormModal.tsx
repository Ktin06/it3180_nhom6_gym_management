import { Alert, Button, Input, Modal } from 'antd'
import { useState, type FormEvent } from 'react'
import '../../classes/class-calendar.css'
import '../hr.css'
import type { SalaryInput, StaffMember } from '../types/hr'

const MAX_SALARY = 1_000_000_000

/** Số nguyên VND, viết liền hoặc ngăn hàng nghìn bằng dấu chấm; chuỗi khác trả `undefined`, không tự đoán. */
function parseSalary(text: string) {
  if (!/^(\d+|\d{1,3}(\.\d{3})+)$/.test(text)) return undefined
  const value = Number(text.replaceAll('.', ''))
  return value <= MAX_SALARY ? value : undefined
}

/** Phần trăm 0–100, tối đa 2 chữ số thập phân; để trống là không có hoa hồng. */
function parsePercent(text: string) {
  if (text === '') return null
  if (!/^\d{1,3}([.,]\d{1,2})?$/.test(text)) return undefined
  const value = Number(text.replace(',', '.'))
  return value <= 100 ? value : undefined
}

export function SalaryFormModal({
  member,
  saving,
  blocked,
  serverError,
  onSubmit,
  onClose,
}: {
  member: StaffMember
  saving: boolean
  blocked: boolean
  serverError?: string
  onSubmit: (input: SalaryInput) => void
  onClose: () => void
}) {
  const [edits, setEdits] = useState<{ salary?: string; percent?: string }>({})
  const [error, setError] = useState('')
  const trainer = member.role === 'TRAINER'
  const salary = edits.salary ?? String(member.baseSalary)
  const percent = edits.percent ?? String(member.commissionPercent ?? '').replace('.', ',')
  const set = (change: typeof edits) => {
    if (!saving) setEdits((previous) => ({ ...previous, ...change }))
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    if (saving || blocked) return
    const baseSalary = parseSalary(salary.trim())
    if (baseSalary === undefined) {
      setError('Lương cứng là số nguyên từ 0 đến 1.000.000.000 đ.')
      return
    }
    const commissionPercent = trainer ? parsePercent(percent.trim()) : null
    if (commissionPercent === undefined) {
      setError('Tỷ lệ hoa hồng từ 0 đến 100%, tối đa 2 chữ số thập phân.')
      return
    }
    setError('')
    onSubmit({ baseSalary, commissionPercent })
  }

  const shownError = error || serverError
  return (
    <Modal open title={`Sửa lương · ${member.fullName}`} footer={null} onCancel={onClose}>
      <form className="hr-form" onSubmit={submit} noValidate>
        <label className="class-calendar-field">
          Lương cứng (đ)
          <Input
            inputMode="numeric"
            size="large"
            disabled={saving}
            value={salary}
            onChange={(e) => set({ salary: e.target.value })}
          />
        </label>
        {trainer && (
          <label className="class-calendar-field">
            Tỷ lệ hoa hồng (%)
            <Input
              inputMode="decimal"
              size="large"
              disabled={saving}
              value={percent}
              onChange={(e) => set({ percent: e.target.value })}
            />
          </label>
        )}
        {shownError && <Alert type="error" title={shownError} />}
        <Button type="primary" htmlType="submit" loading={saving} disabled={blocked && !saving}>
          Lưu lương
        </Button>
        <Button onClick={onClose}>Quay lại</Button>
      </form>
    </Modal>
  )
}
