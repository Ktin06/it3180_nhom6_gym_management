import { TrainerAvailabilityPage } from '../features/trainer/pages/TrainerAvailabilityPage'
import { TrainerSchedulePage } from '../features/trainer/pages/TrainerSchedulePage'
import { MemberPtPage } from '../features/trainer/pages/MemberPtPage'
import { ManagerClassesPage } from '../features/classes/pages/ManagerClassesPage'
import { ReceptionClassBookingPage } from '../features/classes/pages/ReceptionClassBookingPage'
import { StaffPtSessionsPage } from '../features/trainer/pages/StaffPtSessionsPage'
import { EquipmentPage } from '../features/equipment/pages/EquipmentPage'
import { InventoryPage } from '../features/sales/pages/InventoryPage'
import { PosPage } from '../features/sales/pages/PosPage'
import { ShiftsPage } from '../features/hr/pages/ShiftsPage'
import { PayrollPage } from '../features/hr/pages/PayrollPage'
import { MyShiftsPage } from '../features/hr/pages/MyShiftsPage'
import { PromotionsPage } from '../features/promotions/pages/PromotionsPage'
import { MembershipChangesPage } from '../features/membership-changes/pages/MembershipChangesPage'
import { ReportsPage } from '../features/reports/pages/ReportsPage'
import { AuditLogPage } from '../features/audit-logs/pages/AuditLogPage'
import { BranchesPage } from '../features/branches/pages/BranchesPage'
import { AchievementsPage } from '../features/gamification/pages/AchievementsPage'
import { BadgeCatalogPage } from '../features/gamification/pages/BadgeCatalogPage'
import type { ReactNode } from 'react'
import { createBrowserRouter, type RouteObject } from 'react-router-dom'
import { HOME_PATH_BY_ROLE, STAFF_ROLES } from '../auth/roles'
import { AuthLayout } from '../layouts/AuthLayout'
import { AuthenticatedShell } from '../layouts/AuthenticatedShell'
import { MemberLayout } from '../layouts/MemberLayout'
import { PublicLayout } from '../layouts/PublicLayout'
import { StaffLayout } from '../layouts/StaffLayout'
import { ForbiddenPage } from '../pages/ForbiddenPage'
import { GuestHomePage } from '../pages/home/GuestHomePage'
import { RoleHomePage } from '../pages/home/RoleHomePage'
import { ChangePasswordPage } from '../features/auth/pages/ChangePasswordPage'
import { ForgotPasswordPage } from '../features/auth/pages/ForgotPasswordPage'
import { LoginPage } from '../features/auth/pages/LoginPage'
import { RegisterPage } from '../features/auth/pages/RegisterPage'
import { ResetPasswordPage } from '../features/auth/pages/ResetPasswordPage'
import { NotFoundPage } from '../pages/NotFoundPage'
import { ProtectedRoute } from '../routes/ProtectedRoute'
import { rolesFor, type ProtectedPath } from '../routes/route-access'
import { MembersPage } from '../features/members/pages/MembersPage'
import { PackagesPage } from '../features/packages/pages/PackagesPage'
import {
  MemberClassCalendarPage,
  PublicClassCalendarPage,
  TrainerClassCalendarPage,
} from '../features/classes/ClassCalendarPages'
import { TrainerAttendancePage } from '../features/classes/TrainerAttendancePage'
import { PublicPricingPage } from '../features/packages/pages/PublicPricingPage'
import { CheckinPage } from '../features/checkins/pages/CheckinPage'
import { SellPackagePage } from '../features/packages/pages/SellPackagePage'
import { DashboardPage } from '../features/dashboard/pages/DashboardPage'
import { InvoicesPage } from '../features/invoices/pages/InvoicesPage'
import { InvoiceDetailPage } from '../features/invoices/pages/InvoiceDetailPage'
import { MemberInvoicePdfPage } from '../features/invoices/pages/MemberInvoicePdfPage'
import { MemberPortalPage } from '../features/member-portal/pages/MemberPortalPage'
// S2-20.2: giao diện học viên của huấn luyện viên (F9)
import { TrainerStudentsPage } from '../features/trainer/pages/TrainerStudentsPage'

/** Route cần đăng nhập; vai trò được vào đọc từ ROUTE_ACCESS (routes/route-access.ts). */
function guarded(path: ProtectedPath, element: ReactNode): RouteObject {
  return {
    path,
    element: <ProtectedRoute allowedRoles={rolesFor(path)}>{element}</ProtectedRoute>,
  }
}

export const routes: RouteObject[] = [
  {
    element: <PublicLayout />,
    children: [
      { path: '/', element: <GuestHomePage /> },
      { path: '/bang-gia', element: <PublicPricingPage /> },
      { path: '/lich-lop', element: <PublicClassCalendarPage /> },
      { path: '/403', element: <ForbiddenPage /> },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
  {
    element: <AuthLayout />,
    children: [
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      { path: '/quen-mat-khau', element: <ForgotPasswordPage /> },
      { path: '/dat-lai-mat-khau', element: <ResetPasswordPage /> },
    ],
  },
  {
    element: (
      <ProtectedRoute allowedRoles={STAFF_ROLES}>
        <StaffLayout />
      </ProtectedRoute>
    ),
    children: [
      ...STAFF_ROLES.map((role) => guarded(HOME_PATH_BY_ROLE[role], <RoleHomePage role={role} />)),
      guarded('/members', <MembersPage />),
      guarded('/packages', <PackagesPage />),
      guarded('/trainer/classes', <TrainerClassCalendarPage />),
      guarded('/trainer/classes/:sessionId/attendance', <TrainerAttendancePage />),
      guarded('/ban-goi', <SellPackagePage />),
      guarded('/checkins', <CheckinPage />),
      guarded('/dashboard', <DashboardPage />),
      guarded('/hoa-don', <InvoicesPage />),
      guarded('/hoa-don/:id', <InvoiceDetailPage />),
      // S2-20.2: giao diện học viên của huấn luyện viên (F9)
      guarded('/pt/hoc-vien', <TrainerStudentsPage />),
      guarded('/pt/lich-ranh', <TrainerAvailabilityPage />),
      guarded('/pt/lich-day', <TrainerSchedulePage />),
      guarded('/classes', <ManagerClassesPage />),
      guarded('/classes/:sessionId/diem-danh', <TrainerAttendancePage />),
      guarded('/classes/dat-ho', <ReceptionClassBookingPage />),
      guarded('/pt/buoi-tap-hoi-vien', <StaffPtSessionsPage />),
      guarded('/thiet-bi', <EquipmentPage />),
      guarded('/kho', <InventoryPage />),
      guarded('/ban-hang', <PosPage />),
      guarded('/nhan-su/ca-lam', <ShiftsPage />),
      guarded('/nhan-su/luong', <PayrollPage />),
      guarded('/ca-cua-toi', <MyShiftsPage />),
      guarded('/khuyen-mai', <PromotionsPage />),
      guarded('/bao-luu-chuyen-nhuong', <MembershipChangesPage />),
      guarded('/bao-cao', <ReportsPage />),
      guarded('/nhat-ky', <AuditLogPage />),
      guarded('/branches', <BranchesPage />),
      guarded('/huy-hieu', <BadgeCatalogPage />),
      // Trang mới của nhân viên: thêm một dòng guarded(...) ở đây.
    ],
  },
  {
    element: (
      <ProtectedRoute allowedRoles={['MEMBER']}>
        <MemberLayout />
      </ProtectedRoute>
    ),
    children: [
      guarded(HOME_PATH_BY_ROLE.MEMBER, <RoleHomePage role="MEMBER" />),
      guarded('/member/classes', <MemberClassCalendarPage />),
      guarded('/member/invoices/:id/pdf', <MemberInvoicePdfPage />),
      guarded('/member/memberships', <MemberPortalPage />),
      guarded('/member/pt', <MemberPtPage />),
      guarded('/member/thanh-tich', <AchievementsPage />),
      // Trang mới của hội viên: thêm một dòng guarded(...) ở đây.
    ],
  },
  {
    element: (
      <ProtectedRoute allowedRoles={rolesFor('/doi-mat-khau')}>
        <AuthenticatedShell />
      </ProtectedRoute>
    ),
    children: [guarded('/doi-mat-khau', <ChangePasswordPage />)],
  },
]

export const router = createBrowserRouter(routes)
