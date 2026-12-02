import { describe, expect, it } from 'vitest'
import { HOME_PATH_BY_ROLE, ROLES, STAFF_ROLES } from '../auth/roles'
import { canOpen } from '../routes/route-access'
import { groupsForRole, menuForRole, STAFF_MENU } from './staff-menu'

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

  it.each(STAFF_ROLES)('nhóm menu của %s chỉ chứa mục có quyền', (role) => {
    const groups = groupsForRole(role)
    const paths = groups.flatMap((group) => group.items.map((item) => item.path))
    expect(groups.every((group) => group.items.length > 0)).toBe(true)
    expect(paths).toEqual(
      STAFF_MENU.filter((item) => item.label !== 'Trang chủ' && canOpen(role, item.path)).map(
        (item) => item.path,
      ),
    )
    expect(groups.some((group) => group.label === 'Chuỗi')).toBe(role === 'SUPER_ADMIN')
  })

  it('mỗi vai trò nhân viên thấy đúng một mục Trang chủ, là trang chủ của mình', () => {
    for (const role of STAFF_ROLES) {
      const homes = menuForRole(role).filter((item) => item.label === 'Trang chủ')
      expect(homes.map((item) => item.path)).toEqual([HOME_PATH_BY_ROLE[role]])
    }
  })
})
