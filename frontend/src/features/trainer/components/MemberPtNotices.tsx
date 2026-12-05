import { Alert, Space } from 'antd'
import { useMemberPtActions } from '../member-pt-actions'

/**
 * Kết quả đặt và hủy buổi PT. Tab nào của trang cũng đặt khối này ở chỗ người dùng đang thao tác, nên yêu cầu xong lúc
 * đang xem tab khác, hoặc vừa rời trang rồi quay lại, thì kết quả vẫn hiện.
 */
export function MemberPtNotices() {
  const { actions, ledger } = useMemberPtActions()
  if (ledger.notices.length === 0) return null

  return (
    <Space orientation="vertical" size={8} style={{ width: '100%' }}>
      {ledger.notices.map((notice) => (
        <Alert
          key={notice.key}
          type={notice.kind}
          showIcon
          closable
          onClose={() => actions.dismissNotice(notice.key)}
          title={notice.title}
          description={notice.text}
        />
      ))}
    </Space>
  )
}
