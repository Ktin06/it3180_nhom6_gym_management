import type { PageQuery } from '../../../services/list-types'

export type EquipmentStatus = 'GOOD' | 'BROKEN' | 'MAINTENANCE' | 'RETIRED'
export type MaintenanceStatus = 'REPORTED' | 'SCHEDULED' | 'IN_PROGRESS' | 'DONE'

export interface Room {
  id: number
  branchId: number
  name: string
  status: string
}

export interface Equipment {
  id: number
  branchId: number
  code: string | null
  name: string
  type: string | null
  roomId: number | null
  roomName: string | null
  purchasedAt: string | null
  status: EquipmentStatus
  openLog: Pick<MaintenanceLog, 'id' | 'status' | 'issue' | 'scheduledDate'> | null
}

export interface EquipmentInput {
  name: string
  code: string | null
  type: string | null
  roomId: number | null
  purchasedAt: string | null
}

export interface EquipmentQuery extends PageQuery {
  branchId?: number
  roomId?: number
  status?: EquipmentStatus
  q?: string
}

export interface MaintenanceLog {
  id: number
  equipmentId: number
  equipmentName: string
  equipmentCode: string | null
  equipmentStatus: EquipmentStatus
  roomName: string | null
  issue: string
  status: MaintenanceStatus
  reportedBy: number | null
  reportedByName: string | null
  reportedDate: string
  scheduledDate: string | null
  completedDate: string | null
  cost: number | null
  createdAt: string
}

export interface MaintenanceQuery extends PageQuery {
  branchId?: number
  status?: MaintenanceStatus
  from?: string
  to?: string
}
