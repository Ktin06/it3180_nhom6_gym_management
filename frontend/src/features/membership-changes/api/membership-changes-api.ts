import { http } from '../../../services/http'
import type { PageResponse } from '../../../services/list-types'
import type {
  ChangeQuery,
  FreezeInput,
  FreezeRequest,
  TransferInput,
  TransferRequest,
} from '../types/membership-changes'

export const membershipChangesApi = {
  freezes: async (params: ChangeQuery) =>
    (await http.get<PageResponse<FreezeRequest>>('/membership-freezes', { params })).data,
  transfers: async (params: ChangeQuery) =>
    (await http.get<PageResponse<TransferRequest>>('/membership-transfers', { params })).data,
  createFreeze: async (input: FreezeInput) =>
    (await http.post<FreezeRequest>('/membership-freezes', input)).data,
  createTransfer: async (input: TransferInput) =>
    (await http.post<TransferRequest>('/membership-transfers', input)).data,
  decide: async (id: number, action: 'approve' | 'reject' | 'cancel') => {
    await http.post(`/membership-freezes/${id}/${action}`)
  },
}
