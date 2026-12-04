import { Tabs, Typography } from 'antd'
import { useState } from 'react'
import '../../../components/feature-pages.css'
import { memberPtApi } from '../api/member-pt-api'
import { MemberPtBookTab } from '../components/MemberPtBookTab'
import { MemberPtSessionsTab } from '../components/MemberPtSessionsTab'
import { ProgressTab } from '../components/ProgressTab'
import '../trainer.css'

// ProgressTab dùng chung với huấn luyện viên; hội viên đọc của chính mình theo token (AC-F9.6.1-01).
const ownProgress = {
  getProgress: (_memberId: number, query?: Parameters<typeof memberPtApi.progress>[0]) =>
    memberPtApi.progress(query),
}

export function MemberPtPage() {
  const [tab, setTab] = useState('book')
  // Yêu cầu đặt có thể xong sau khi đã chuyển tab: đổi key để danh sách buổi tải lại.
  const [bookedCount, setBookedCount] = useState(0)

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
          {
            key: 'book',
            label: 'Đặt buổi',
            children: <MemberPtBookTab onBooked={() => setBookedCount((count) => count + 1)} />,
          },
          {
            key: 'sessions',
            label: 'Buổi của tôi',
            children: <MemberPtSessionsTab key={bookedCount} />,
          },
          {
            key: 'progress',
            label: 'Tiến độ',
            children: <ProgressTab memberId={0} api={ownProgress} />,
          },
        ]}
      />
    </section>
  )
}
