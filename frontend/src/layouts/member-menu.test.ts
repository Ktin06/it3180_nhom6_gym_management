import { describe, expect, it } from 'vitest'
import { canOpen } from '../routes/route-access'
import { MEMBER_MENU, memberMenu } from './member-menu'

describe('menu hội viên', () => {
  it('hội viên có đúng năm mục đã bật', () => {
    expect(memberMenu().every((item) => item.ready)).toBe(true)
    expect(memberMenu().map((item) => item.path)).toEqual([
      '/member',
      '/member/memberships',
      '/member/classes',
      '/member/pt',
      '/member/thanh-tich',
    ])
  })

  it('mục đã bật (ready) nào cũng đã khai báo quyền cho hội viên trong ROUTE_ACCESS', () => {
    for (const item of MEMBER_MENU.filter((i) => i.ready)) {
      expect(canOpen('MEMBER', item.path), item.path).toBe(true)
    }
  })
})
