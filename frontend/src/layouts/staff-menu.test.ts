import { describe, expect, it } from 'vitest'
import { HOME_PATH_BY_ROLE, ROLES, STAFF_ROLES } from '../auth/roles'
import { canOpen } from '../routes/route-access'
import { groupsForRole, menuForRole, STAFF_MENU } from './staff-menu'

const expectedGroups = {
  SUPER_ADMIN: {
    Quầy: ['/members', '/hoa-don', '/bao-luu-chuyen-nhuong'],
    'Lớp và PT': ['/classes'],
    'Vận hành': [
      '/packages',
      '/khuyen-mai',
      '/thiet-bi',
      '/kho',
      '/nhan-su/ca-lam',
      '/nhan-su/luong',
    ],
    'Báo cáo': ['/dashboard', '/bao-cao', '/nhat-ky'],
    Chuỗi: ['/branches', '/huy-hieu'],
  },
  BRANCH_MANAGER: {
    Quầy: [
      '/members',
      '/ban-hang',
      '/checkins',
      '/hoa-don',
      '/bao-luu-chuyen-nhuong',
      '/classes/dat-ho',
      '/pt/buoi-tap-hoi-vien',
    ],
    'Lớp và PT': ['/classes'],
    'Vận hành': [
      '/packages',
      '/khuyen-mai',
      '/thiet-bi',
      '/kho',
      '/nhan-su/ca-lam',
      '/nhan-su/luong',
      '/ca-cua-toi',
    ],
    'Báo cáo': ['/dashboard', '/bao-cao', '/nhat-ky'],
  },
  RECEPTIONIST: {
    Quầy: [
      '/members',
      '/ban-goi',
      '/ban-hang',
      '/checkins',
      '/hoa-don',
      '/bao-luu-chuyen-nhuong',
      '/classes/dat-ho',
      '/pt/buoi-tap-hoi-vien',
    ],
    'Vận hành': ['/packages', '/thiet-bi', '/ca-cua-toi'],
    'Báo cáo': ['/dashboard'],
  },
  TRAINER: {
    'Lớp và PT': ['/trainer/classes', '/pt/lich-ranh', '/pt/lich-day', '/pt/hoc-vien'],
    'Vận hành': ['/thiet-bi', '/ca-cua-toi'],
  },
  MEMBER: {},
}

describe('menu quản lý F2/F3', () => {
  it.each(['SUPER_ADMIN', 'BRANCH_MANAGER', 'RECEPTIONIST'] as const)(
    '%s có thể mở hội viên và gói tập',
    (role) => {
      const paths = menuForRole(role)
        .filter((item) => item.ready)
        .map((item) => item.path)
      expect(paths).toContain('/members')
      expect(paths).toContain('/packages')
    },
  )

  it.each(['TRAINER', 'MEMBER'] as const)('%s không có menu tra cứu nội bộ', (role) => {
    expect(menuForRole(role).map((item) => item.path)).not.toContain('/members')
    expect(menuForRole(role).map((item) => item.path)).not.toContain('/packages')
  })
})

describe('menu nhân viên đọc quyền từ ROUTE_ACCESS', () => {
  it('TC-F17.2.2-03b: chỉ chủ chuỗi và quản lý chi nhánh có mục Nhật ký hoạt động', () => {
    for (const role of ROLES) {
      const hasAuditLog = menuForRole(role).some((item) => item.path === '/nhat-ky')
      expect(hasAuditLog, role).toBe(role === 'SUPER_ADMIN' || role === 'BRANCH_MANAGER')
    }
  })

  it('TC-F5.3.1-08i: menu Thanh toán bật đúng vai trò theo quyền route', () => {
    for (const role of ['SUPER_ADMIN', 'BRANCH_MANAGER', 'RECEPTIONIST'] as const) {
      expect(menuForRole(role).some((item) => item.path === '/hoa-don' && item.ready)).toBe(true)
    }
    for (const role of ['TRAINER', 'MEMBER'] as const) {
      expect(menuForRole(role).some((item) => item.path === '/hoa-don')).toBe(false)
    }
  })
  it('mục đã bật (ready) nào cũng có ít nhất một vai trò được mở trong ROUTE_ACCESS', () => {
    for (const item of STAFF_MENU.filter((i) => i.ready)) {
      expect(
        ROLES.some((role) => canOpen(role, item.path)),
        item.path,
      ).toBe(true)
    }
  })

  it.each(ROLES)('nhóm menu của %s khớp phân công S3-10', (role) => {
    expect(
      groupsForRole(role).map(({ label, items }) => [label, items.map(({ path }) => path)]),
    ).toEqual(Object.entries(expectedGroups[role]))
  })

  it('mỗi vai trò nhân viên thấy đúng một mục Trang chủ, là trang chủ của mình', () => {
    for (const role of STAFF_ROLES) {
      const homes = menuForRole(role).filter((item) => item.label === 'Trang chủ')
      expect(homes.map((item) => item.path)).toEqual([HOME_PATH_BY_ROLE[role]])
    }
  })
})
