import { matchPath } from 'react-router-dom'
import { MEMBER_MANAGEMENT_ROLES, ROLES, type Role } from '../auth/roles'

export interface RouteAccessRule {
  /** Vai trò được mở trang. */
  roles: readonly Role[]
  /** true: mọi đường dẫn con (ví dụ `/reception/...`) cũng thuộc các vai trò này. */
  includeChildren?: boolean
}

export type RouteAccessTable = Readonly<Record<string, RouteAccessRule>>

/**
 * Danh sách duy nhất: trang cần đăng nhập → vai trò được mở.
 * Router (bọc ProtectedRoute), điều hướng sau đăng nhập và menu đều đọc bảng này.
 * Thêm trang mới: thêm một dòng ở đây trước, rồi mới thêm route và mục menu.
 * Đường dẫn viết theo cú pháp React Router, có thể có tham số, ví dụ `/members/:id`.
 *
 * Đây chỉ là trải nghiệm người dùng; backend vẫn kiểm tra vai trò và quyền sở hữu (S3).
 */
export const ROUTE_ACCESS = {
  // Trang chủ từng vai trò (khớp HOME_PATH_BY_ROLE), gồm cả trang con.
  '/admin': { roles: ['SUPER_ADMIN'], includeChildren: true },
  '/manager': { roles: ['BRANCH_MANAGER'], includeChildren: true },
  '/reception': { roles: ['RECEPTIONIST'], includeChildren: true },
  '/trainer': { roles: ['TRAINER'], includeChildren: true },
  '/member': { roles: ['MEMBER'], includeChildren: true },
  // Trang chức năng của nhân viên.
  '/checkins': { roles: ['RECEPTIONIST', 'BRANCH_MANAGER'] }, // F4
  '/members': { roles: MEMBER_MANAGEMENT_ROLES }, // F2
  '/packages': { roles: MEMBER_MANAGEMENT_ROLES }, // F3
  '/doi-mat-khau': { roles: ROLES }, // F1
  '/member/classes': { roles: ['MEMBER'] },
  '/trainer/classes': { roles: ['TRAINER'] },
  '/trainer/classes/:sessionId/attendance': { roles: ['TRAINER'] },
  '/ban-goi': { roles: ['RECEPTIONIST'] }, // F3
  // S2-12.2: giao diện dashboard cơ bản (F6)
  '/dashboard': { roles: ['SUPER_ADMIN', 'BRANCH_MANAGER', 'RECEPTIONIST'] }, // F6
  '/hoa-don': { roles: MEMBER_MANAGEMENT_ROLES }, // F5
  '/hoa-don/:id': { roles: MEMBER_MANAGEMENT_ROLES }, // F5
  '/member/invoices/:id/pdf': { roles: ['MEMBER'] }, // F5, điểm vào từ lịch sử F7
  '/member/memberships': { roles: ['MEMBER'] }, // F7
  // S2-20.2: giao diện học viên của huấn luyện viên (F9)
  '/pt/hoc-vien': { roles: ['TRAINER'] }, // F9
  '/pt/lich-ranh': { roles: ['TRAINER'] },
  '/pt/lich-day': { roles: ['TRAINER'] },
  '/member/pt': { roles: ['MEMBER'] },
  '/classes': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/classes/:sessionId/diem-danh': { roles: ['BRANCH_MANAGER'] },
  '/classes/dat-ho': { roles: ['RECEPTIONIST', 'BRANCH_MANAGER'] },
  '/pt/buoi-tap-hoi-vien': { roles: ['RECEPTIONIST', 'BRANCH_MANAGER'] },
  '/thiet-bi': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN', 'RECEPTIONIST', 'TRAINER'] },
  '/kho': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/ban-hang': { roles: ['RECEPTIONIST', 'BRANCH_MANAGER'] },
  '/nhan-su/ca-lam': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/nhan-su/luong': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/ca-cua-toi': { roles: ['RECEPTIONIST', 'TRAINER', 'BRANCH_MANAGER'] },
  '/khuyen-mai': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/bao-luu-chuyen-nhuong': { roles: ['RECEPTIONIST', 'BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/bao-cao': { roles: ['BRANCH_MANAGER', 'SUPER_ADMIN'] },
  '/nhat-ky': { roles: ['SUPER_ADMIN', 'BRANCH_MANAGER'] },
  '/branches': { roles: ['SUPER_ADMIN'] },
  '/huy-hieu': { roles: ['SUPER_ADMIN'] },
  '/member/thanh-tich': { roles: ['MEMBER'] },
} satisfies RouteAccessTable

/** Đường dẫn đã khai báo quyền; viết sai tên thì TypeScript báo lỗi. */
export type ProtectedPath = keyof typeof ROUTE_ACCESS

/** Vai trò được mở một trang đã khai báo; router dùng để bọc ProtectedRoute. */
export function rolesFor(path: ProtectedPath): Role[] {
  return [...ROUTE_ACCESS[path].roles]
}

/** Vai trò có được mở đường dẫn thật (pathname, không gồm query) này không. */
export function canOpen(
  role: Role,
  pathname: string,
  access: RouteAccessTable = ROUTE_ACCESS,
): boolean {
  return Object.entries(access).some(
    ([path, rule]) =>
      rule.roles.includes(role) &&
      matchPath({ path, end: !rule.includeChildren, caseSensitive: true }, pathname) !== null,
  )
}
