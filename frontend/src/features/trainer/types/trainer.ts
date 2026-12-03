export type PtSessionStatus = 'BOOKED' | 'DONE' | 'CANCELLED' | 'NO_SHOW'

export interface PtSessionScheduleItem {
  id: number
  memberId: number
  memberCode: string
  memberName: string
  membershipId: number
  branchId: number
  startAt: string
  endAt: string
  status: PtSessionStatus
  note: string | null
}

export interface TrainerScheduleResponse {
  trainerId: number
  branchId: number
  from: string
  to: string
  ptSessions: PtSessionScheduleItem[]
}

export interface TrainerScheduleQuery {
  from?: string
  to?: string
}

export interface TrainerStudent {
  memberId: number
  memberCode: string
  fullName: string
  homeBranchId: number
  viaPt: boolean
  viaClass: boolean
}

export interface WorkoutPlanExercise {
  name: string
  sets?: number | null
  reps?: number | null
}

export interface WorkoutPlanSession {
  session: number
  exercises: WorkoutPlanExercise[]
}

export interface WorkoutPlanInput {
  title: string
  content: WorkoutPlanSession[]
  startDate?: string | null
  endDate?: string | null
}

export interface WorkoutPlan {
  id: number
  trainerId: number
  trainerName: string
  memberId: number
  title: string
  content: WorkoutPlanSession[]
  startDate: string | null
  endDate: string | null
  createdAt: string
}

export interface WorkoutLogInput {
  ptSessionId?: number | null
  loggedAt: string
  exercise: string
  sets?: number | null
  reps?: number | null
  weight?: number | null
}

export interface WorkoutLog {
  id: number
  memberId: number
  ptSessionId: number | null
  loggedAt: string
  exercise: string
  sets: number | null
  reps: number | null
  weight: number | null
  createdAt: string
}

export interface BodyMetricInput {
  measuredAt: string
  weight?: number | null
  height?: number | null
  bodyFat?: number | null
  muscleMass?: number | null
  note?: string | null
}

export interface BodyMetric {
  id: number
  memberId: number
  measuredAt: string
  weight: number | null
  height: number | null
  bodyFat: number | null
  muscleMass: number | null
  note: string | null
  recordedBy: number | null
  createdAt: string
}

export interface ProgressQuery {
  from?: string
  to?: string
}

export interface ProgressResponse {
  memberId: number
  memberCode: string
  fullName: string
  from: string
  to: string
  bodyMetrics: BodyMetric[]
  workoutLogs: WorkoutLog[]
}

export interface TrainerStudentsGateway {
  listStudents(): Promise<TrainerStudent[]>
  listWorkoutPlans(memberId: number): Promise<WorkoutPlan[]>
  createWorkoutPlan(memberId: number, input: WorkoutPlanInput): Promise<WorkoutPlan>
  createWorkoutLog(memberId: number, input: WorkoutLogInput): Promise<WorkoutLog>
  listBodyMetrics(memberId: number): Promise<BodyMetric[]>
  createBodyMetric(memberId: number, input: BodyMetricInput): Promise<BodyMetric>
  getProgress(memberId: number, query?: ProgressQuery): Promise<ProgressResponse>
  getSchedule(query?: TrainerScheduleQuery): Promise<TrainerScheduleResponse>
}

/** Một buổi PT trả về từ API tra cứu buổi của hội viên hoặc buổi quá hạn chưa xác nhận (M-06). */
export interface PtSessionListItemDto {
  id: number
  trainerId: number
  trainerCode: string
  trainerName: string
  memberId: number
  memberCode: string
  memberName: string
  membershipId: number
  branchId: number
  startAt: string
  endAt: string
  status: PtSessionStatus
  confirmedAt: string | null
  cancelledAt: string | null
  note: string | null
}

/** Kết quả xác nhận đã diễn ra hoặc ghi vắng buổi PT (PATCH confirm / no-show). */
export interface PtSessionCompletionDto {
  id: number
  trainerId: number
  memberId: number
  membershipId: number
  branchId: number
  startAt: string
  endAt: string
  status: PtSessionStatus
  confirmedAt: string | null
  commissionAmount: number | null
  remainingSessions: number
  membershipStatus: string
  activatedMembershipId: number | null
  movedSessionIds: number[]
  cancelledSessionIds: number[]
}

export interface MemberPtSessionsQuery {
  from?: string
  to?: string
}
