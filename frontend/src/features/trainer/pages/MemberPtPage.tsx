import { Space, Tabs, Typography } from 'antd'
import { useState } from 'react'
import '../../../components/feature-pages.css'
import { memberPtApi } from '../api/member-pt-api'
import { MemberPtBookTab } from '../components/MemberPtBookTab'
import { MemberPtNotices } from '../components/MemberPtNotices'
import { MemberPtSessionsTab } from '../components/MemberPtSessionsTab'
import { ProgressTab } from '../components/ProgressTab'
import { useMemberPtActions } from '../member-pt-actions'
import '../trainer.css'

// ProgressTab dùng chung với huấn luyện viên; hội viên đọc của chính mình theo token (AC-F9.6.1-01).
const ownProgress = {
  getProgress: (_memberId: number, query?: Parameters<typeof memberPtApi.progress>[0]) =>
    memberPtApi.progress(query),
}

export function MemberPtPage() {
  const [tab, setTab] = useState('book')
  const { ledger } = useMemberPtActions()

  return (
    <section aria-labelledby="member-pt-heading">
      <Typography.Title level={2} id="member-pt-heading">
        Tập với huấn luyện viên
      </Typography.Title>
      <Typography.Paragraph type="secondary">Giờ Việt Nam</Typography.Paragraph>
      <Tabs
        activeKey={tab}
        onChange={setTab}
        destroyOnHidden
        items={[
          { key: 'book', label: 'Đặt buổi', children: <MemberPtBookTab /> },
          { key: 'sessions', label: 'Buổi của tôi', children: <MemberPtSessionsTab /> },
          {
            key: 'progress',
            label: 'Tiến độ',
            children: (
              <Space orientation="vertical" size={12} style={{ width: '100%' }}>
                {ledger.notices.length > 0 && <MemberPtNotices />}
                <ProgressTab memberId={0} api={ownProgress} />
              </Space>
            ),
          },
        ]}
      />
    </section>
  )
}
