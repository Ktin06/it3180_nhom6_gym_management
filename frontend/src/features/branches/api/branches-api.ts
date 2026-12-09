import { http } from '../../../services/http'
import type { Status } from '../../../services/list-types'
import type { Branch, BranchInput, BranchOpenItems, CreateBranchInput } from '../types/branch'

export const branchesApi = {
  async list(status?: Status) {
    return (
      status
        ? await http.get<Branch[]>('/branches', { params: { status } })
        : await http.get<Branch[]>('/branches')
    ).data
  },
  async detail(id: number) {
    return (await http.get<Branch>(`/branches/${id}`)).data
  },
  async create(input: CreateBranchInput) {
    return (await http.post<Branch>('/branches', input)).data
  },
  async update(id: number, input: BranchInput) {
    return (await http.put<Branch>(`/branches/${id}`, input)).data
  },
  async openItems(id: number) {
    return (await http.get<BranchOpenItems>(`/branches/${id}/open-items`)).data
  },
  async deactivate(id: number) {
    return (await http.put<Branch>(`/branches/${id}/deactivate`)).data
  },
  async activate(id: number) {
    return (await http.put<Branch>(`/branches/${id}/activate`)).data
  },
}
