import { Card, Flex, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { HOME_PATH_BY_ROLE, ROLE_LABELS, type Role } from '../../auth/roles'
import { memberMenu } from '../../layouts/member-menu'
import type { MenuGroup } from '../../layouts/menu'
import { groupsForRole } from '../../layouts/staff-menu'

/** Trang chủ của từng vai trò: lối tắt tới các chức năng, lấy từ chính menu nên luôn khớp quyền. */
export function RoleHomePage({ role }: { role: Role }) {
  return (
    <Flex vertical gap={24}>
      <div>
        <Typography.Title level={3}>Trang chủ – {ROLE_LABELS[role]}</Typography.Title>
        <Typography.Text type="secondary">Chọn chức năng cần dùng.</Typography.Text>
      </div>
      {shortcutGroups(role).map((group) => (
        <section key={group.label}>
          <Typography.Title level={5}>{group.label}</Typography.Title>
          <div style={gridStyle}>
            {group.items
              .filter((item) => item.ready)
              .map((item) => (
                <Link key={item.path} to={item.path}>
                  <Card size="small" hoverable style={{ height: '100%' }}>
                    <Flex gap={8} align="center">
                      {item.icon}
                      <span>{item.label}</span>
                    </Flex>
                  </Card>
                </Link>
              ))}
          </div>
        </section>
      ))}
    </Flex>
  )
}

function shortcutGroups(role: Role): MenuGroup[] {
  if (role !== 'MEMBER') return groupsForRole(role)
  const items = memberMenu().filter((item) => item.path !== HOME_PATH_BY_ROLE.MEMBER)
  return [{ label: 'Chức năng của bạn', items }]
}

/** Hai cột ở màn hình 360px, nhiều cột hơn khi rộng. */
const gridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fill, minmax(150px, 1fr))',
  gap: 12,
}
