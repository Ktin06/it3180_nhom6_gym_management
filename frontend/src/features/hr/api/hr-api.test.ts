import { beforeEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { hrApi } from './hr-api'

beforeEach(() => {
  vi.restoreAllMocks()
  for (const method of ['get', 'post', 'put', 'delete'] as const) {
    vi.spyOn(http, method).mockResolvedValue({ data: {} })
  }
})

describe('API ca làm và nhân viên (F13)', () => {
  it('gửi đúng đường dẫn và tham số khi xem ca', async () => {
    await hrApi.shifts({ from: '2026-12-07', to: '2026-12-13', staffId: 4, branchId: 2 })
    expect(http.get).toHaveBeenLastCalledWith('/hr/shifts', {
      params: { from: '2026-12-07', to: '2026-12-13', staffId: 4, branchId: 2 },
    })
    await hrApi.myShifts({ from: '2026-12-07', to: '2026-12-13' })
    expect(http.get).toHaveBeenLastCalledWith('/hr/my-shifts', {
      params: { from: '2026-12-07', to: '2026-12-13' },
    })
  })

  it('gửi đúng đường dẫn và thân khi xếp, sửa, bỏ ca và chấm công', async () => {
    const shift = { staffId: 4, date: '2026-12-10', startTime: '06:00', endTime: '14:00' }
    await hrApi.createShift(shift)
    expect(http.post).toHaveBeenLastCalledWith('/hr/shifts', shift)
    await hrApi.updateShift(51, shift)
    expect(http.put).toHaveBeenLastCalledWith('/hr/shifts/51', shift)
    await hrApi.deleteShift(51)
    expect(http.delete).toHaveBeenLastCalledWith('/hr/shifts/51')
    const attendance = { status: 'LATE' as const, checkInTime: '06:25', checkOutTime: null }
    await hrApi.recordAttendance(51, attendance)
    expect(http.put).toHaveBeenLastCalledWith('/hr/shifts/51/attendance', attendance)
  })

  it('gửi đúng đường dẫn khi xem nhân viên và sửa lương', async () => {
    await hrApi.staff(undefined)
    expect(http.get).toHaveBeenLastCalledWith('/hr/staff', { params: { branchId: undefined } })
    await hrApi.staff(2)
    expect(http.get).toHaveBeenLastCalledWith('/hr/staff', { params: { branchId: 2 } })
    await hrApi.updateSalary(4, { baseSalary: 6_500_000, commissionPercent: 12.5 })
    expect(http.put).toHaveBeenLastCalledWith('/hr/staff/4/salary', {
      baseSalary: 6_500_000,
      commissionPercent: 12.5,
    })
  })

  it('gửi đúng đường dẫn khi xem, tính, chốt và đánh dấu đã trả bảng lương', async () => {
    await hrApi.payroll({ month: '2026-11', branchId: 2 })
    expect(http.get).toHaveBeenLastCalledWith('/hr/payrolls', {
      params: { month: '2026-11', branchId: 2 },
    })
    await hrApi.calculatePayroll('2026-11')
    expect(http.post).toHaveBeenLastCalledWith('/hr/payrolls/calculate', { month: '2026-11' })
    await hrApi.confirmPayroll('2026-11')
    expect(http.post).toHaveBeenLastCalledWith('/hr/payrolls/confirm', { month: '2026-11' })
    await hrApi.markPayrollPaid('2026-11', [31])
    expect(http.post).toHaveBeenLastCalledWith('/hr/payrolls/mark-paid', {
      month: '2026-11',
      payrollIds: [31],
    })
  })
})
