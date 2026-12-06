import { Alert } from 'antd'
import type { ClassActions, ClassActionsSnapshot } from '../class-actions'

/** Kết quả các thao tác ghi của một nhóm; mỗi câu đóng được. */
export function ClassNotices({
  actions,
  ledger,
}: {
  actions: ClassActions
  ledger: ClassActionsSnapshot
}) {
  return ledger.notices.map((notice) => (
    <Alert
      key={notice.key}
      showIcon
      closable
      type={notice.type}
      title={notice.title}
      description={notice.text}
      onClose={() => actions.dismissNotice(notice.key)}
    />
  ))
}
