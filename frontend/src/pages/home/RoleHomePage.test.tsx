import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { HOME_PATH_BY_ROLE, ROLE_LABELS, ROLES, STAFF_ROLES } from '../../auth/roles'
import { memberMenu } from '../../layouts/member-menu'
import { groupsForRole } from '../../layouts/staff-menu'
import { RoleHomePage } from './RoleHomePage'

function renderHome(role: (typeof ROLES)[number]) {
  render(
    <MemoryRouter>
      <RoleHomePage role={role} />
    </MemoryRouter>,
  )
}

const linkPaths = () => screen.getAllByRole('link').map((link) => link.getAttribute('href'))

describe('RoleHomePage', () => {
  it.each(STAFF_ROLES)('%s thấy lối tắt tới đúng các mục trong menu của mình', (role) => {
    renderHome(role)
    const groups = groupsForRole(role)
    expect(linkPaths()).toEqual(groups.flatMap((group) => group.items.map((item) => item.path)))
    for (const group of groups) {
      expect(screen.getByRole('heading', { name: group.label })).toBeInTheDocument()
    }
  })

  it('hội viên thấy lối tắt tới các mục của thanh điều hướng, trừ chính trang chủ', () => {
    renderHome('MEMBER')
    expect(linkPaths()).toEqual(
      memberMenu()
        .map((item) => item.path)
        .filter((path) => path !== HOME_PATH_BY_ROLE.MEMBER),
    )
  })

  it.each(ROLES)('trang chủ của %s ghi tên vai trò và không còn nội dung tạm', (role) => {
    renderHome(role)
    expect(
      screen.getByRole('heading', { level: 3, name: new RegExp(ROLE_LABELS[role]) }),
    ).toBeInTheDocument()
    expect(screen.queryByText(/sẽ bổ sung/i)).not.toBeInTheDocument()
  })
})
