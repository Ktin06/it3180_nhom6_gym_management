import { http } from '../../../services/http'
import type { ProgressQuery, ProgressResponse } from '../types/trainer'

export interface PtTrainerOption {
  id: number
  fullName: string
  specialties: string | null
}
export interface PtAvailability {
  id: number
  dayOfWeek: number
  startTime: string
  endTime: string
}
export type MemberPtStatus = 'BOOKED' | 'DONE' | 'CANCELLED' | 'NO_SHOW'
export interface MemberPtSession {
  id: number
  trainerName: string
  startAt: string
  endAt: string
  status: MemberPtStatus
}

export const memberPtApi = {
  trainers: async () => (await http.get<PtTrainerOption[]>('/trainers')).data,
  availabilities: async (trainerId: number) =>
    (await http.get<PtAvailability[]>(`/trainers/${trainerId}/availabilities`)).data,
  book: async (trainerId: number, startAt: string) => {
    await http.post('/pt-sessions', { trainerId, startAt })
  },
  sessions: async () => (await http.get<MemberPtSession[]>('/members/me/pt-sessions')).data,
  cancel: async (sessionId: number) => {
    await http.post(`/pt-sessions/${sessionId}/cancel`)
  },
  progress: async (query?: ProgressQuery) =>
    (await http.get<ProgressResponse>('/me/progress', { params: query })).data,
}
