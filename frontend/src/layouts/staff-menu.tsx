import {
  BarChartOutlined,
  CalendarOutlined,
  DollarOutlined,
  HomeOutlined,
  IdcardOutlined,
  LoginOutlined,
  ShopOutlined,
  ShoppingCartOutlined,
  TeamOutlined,
  TrophyOutlined,
} from '@ant-design/icons'
import type { ReactNode } from 'react'
import { HOME_PATH_BY_ROLE, STAFF_ROLES, type Role } from '../auth/roles'
import type { ProtectedPath } from '../routes/route-access'
import { menuItemsForRole, type MenuGroup, type MenuItem } from './menu'

export type StaffMenuItem = MenuItem

function item(path: ProtectedPath, label: string, icon: ReactNode): MenuItem {
  return { path, label, icon, ready: true }
}

export const STAFF_HOME = STAFF_ROLES.map((role) =>
  item(HOME_PATH_BY_ROLE[role], 'Trang chủ', <HomeOutlined />),
)

const groups: MenuGroup[] = [
  {
    label: 'Quầy',
    items: [
      item('/members', 'Hội viên (F2)', <TeamOutlined />),
      item('/ban-goi', 'Bán gói (F3)', <ShoppingCartOutlined />),
      item('/ban-hang', 'Bán hàng', <ShoppingCartOutlined />),
      item('/checkins', 'Check-in (F4)', <LoginOutlined />),
      item('/hoa-don', 'Thanh toán (F5)', <DollarOutlined />),
      item('/bao-luu-chuyen-nhuong', 'Bảo lưu và chuyển nhượng', <IdcardOutlined />),
      item('/classes/dat-ho', 'Đặt lớp hộ', <CalendarOutlined />),
      item('/pt/buoi-tap-hoi-vien', 'Buổi PT của hội viên', <CalendarOutlined />),
    ],
  },
  {
    label: 'Lớp và PT',
    items: [
      item('/classes', 'Lớp học (F8)', <CalendarOutlined />),
      item('/trainer/classes', 'Lịch dạy lớp nhóm', <CalendarOutlined />),
      item('/pt/lich-ranh', 'Lịch rảnh', <CalendarOutlined />),
      item('/pt/lich-day', 'Lịch dạy PT', <CalendarOutlined />),
      item('/pt/hoc-vien', 'Học viên (F9)', <TeamOutlined />),
    ],
  },
  {
    label: 'Vận hành',
    items: [
      item('/packages', 'Gói tập (F3)', <IdcardOutlined />),
      item('/khuyen-mai', 'Khuyến mãi', <ShopOutlined />),
      item('/thiet-bi', 'Thiết bị', <ShopOutlined />),
      item('/kho', 'Kho', <ShopOutlined />),
      item('/nhan-su/ca-lam', 'Ca làm', <CalendarOutlined />),
      item('/nhan-su/luong', 'Lương', <DollarOutlined />),
      item('/ca-cua-toi', 'Ca của tôi', <CalendarOutlined />),
    ],
  },
  {
    label: 'Báo cáo',
    items: [
      item('/dashboard', 'Dashboard (F6)', <BarChartOutlined />),
      item('/bao-cao', 'Báo cáo', <BarChartOutlined />),
      item('/nhat-ky', 'Nhật ký hoạt động', <CalendarOutlined />),
    ],
  },
  {
    label: 'Chuỗi',
    items: [
      item('/branches', 'Chi nhánh (F18)', <ShopOutlined />),
      item('/huy-hieu', 'Huy hiệu', <TrophyOutlined />),
    ],
  },
]

export const STAFF_MENU = [...STAFF_HOME, ...groups.flatMap((group) => group.items)]

export function menuForRole(role: Role) {
  return menuItemsForRole(STAFF_MENU, role)
}

export function groupsForRole(role: Role) {
  return groups
    .map((group) => ({ ...group, items: menuItemsForRole(group.items, role) }))
    .filter((group) => group.items.length > 0)
}
