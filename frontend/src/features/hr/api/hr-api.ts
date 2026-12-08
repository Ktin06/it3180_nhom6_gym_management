import { http } from '../../../services/http'
import type {
  AttendanceInput,
  DateRangeQuery,
  MyShiftList,
  SalaryInput,
  Shift,
  ShiftInput,
  ShiftList,
  ShiftListQuery,
  StaffList,
  StaffMember,
} from '../types/hr'

export const hrApi = {
  shifts: async (query: ShiftListQuery) =>
    (await http.get<ShiftList>('/hr/shifts', { params: query })).data,

  createShift: async (input: ShiftInput) => (await http.post<Shift>('/hr/shifts', input)).data,

  updateShift: async (id: number, input: ShiftInput) =>
    (await http.put<Shift>(`/hr/shifts/${id}`, input)).data,

  deleteShift: async (id: number) => {
    await http.delete(`/hr/shifts/${id}`)
  },

  recordAttendance: async (id: number, input: AttendanceInput) =>
    (await http.put<Shift>(`/hr/shifts/${id}/attendance`, input)).data,

  myShifts: async (query: DateRangeQuery) =>
    (await http.get<MyShiftList>('/hr/my-shifts', { params: query })).data,

  staff: async (branchId: number | undefined) =>
    (await http.get<StaffList>('/hr/staff', { params: { branchId } })).data,

  updateSalary: async (id: number, input: SalaryInput) =>
    (await http.put<StaffMember>(`/hr/staff/${id}/salary`, input)).data,
}
