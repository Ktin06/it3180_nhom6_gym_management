import { http } from '../../../services/http'
import { invoicesApi } from '../../invoices/api/invoices'
import type { MemberPortalGateway } from '../types/member-portal'

/**
 * Client gọi các API cổng hội viên (F7: UC-F7.1–UC-F7.5) và xuất PDF (F5).
 * Không gửi memberId hay số tiền từ trình duyệt (BR-F7.1, S7).
 */
export const memberPortalApi: MemberPortalGateway = {
  listMemberships: async () => (await http.get('/me/memberships')).data,
  listCheckins: async (params) => (await http.get('/me/checkins', { params })).data,
  listInvoices: async (params) => (await http.get('/me/invoices', { params })).data,
  listPublicPackages: async () => (await http.get('/me/packages')).data,
  requestPurchase: async (packageId) =>
    (await http.post('/me/purchase-requests', { packageId })).data,
  requestRenewal: async (membershipId) =>
    (await http.post('/me/renewal-requests', { membershipId })).data,
  downloadInvoicePdf: (invoiceId) => invoicesApi.pdf(invoiceId),
}
