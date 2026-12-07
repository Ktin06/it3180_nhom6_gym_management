import { Empty, Table, Tag, Typography } from 'antd'
import type { Leaderboard } from '../types/gamification'

/** Tối đa 10 dòng dẫn đầu; người xem đứng ngoài đó vẫn thấy hạng của mình ở dưới. */
export function LeaderboardTable({ board }: { board: Leaderboard }) {
  const [year, month] = board.month.split('-')
  const inTop = board.top.some((row) => row.me)
  return (
    <>
      <Typography.Text strong>{`${board.branchName} · Tháng ${month}/${year}`}</Typography.Text>
      {board.top.length === 0 ? (
        <Empty description="Chưa có ai tập trong tháng này" />
      ) : (
        <Table
          // Bằng điểm thì cùng hạng và có thể trùng tên rút gọn: khóa theo vị trí.
          rowKey={(row) => board.top.indexOf(row)}
          dataSource={board.top}
          pagination={false}
          size="small"
          rowClassName={(row) => (row.me ? 'gamification-me' : '')}
          columns={[
            { title: 'Hạng', dataIndex: 'rank', width: 64 },
            {
              title: 'Hội viên',
              render: (_, row) => (
                <span className="gamification-badge-heading">
                  {row.displayName}
                  {row.me && <Tag color="blue">Bạn</Tag>}
                </span>
              ),
            },
            { title: 'Ngày tập', dataIndex: 'days', width: 96, align: 'right' },
          ]}
        />
      )}
      {!inTop && (
        <Typography.Text strong>
          {board.myRank === null
            ? `Chưa có hạng tháng này · ${board.myDays} ngày tập`
            : `Hạng của bạn: ${board.myRank} · ${board.myDays} ngày tập`}
        </Typography.Text>
      )}
    </>
  )
}
