import { Alert, Button, Card, Empty, Input, Space, Tag, Typography } from 'antd'
import { useState, type FormEvent } from 'react'
import { errorMessage } from '../services/api-error'
import type { Status } from '../services/list-types'

export interface StaffLookupMember {
  id: number
  memberCode: string
  fullName: string
  phone: string
  status: Status
  isVisitingMember?: boolean
}

export interface StaffMemberLookupProps<T extends StaffLookupMember = StaffLookupMember> {
  searchMembers: (keyword: string) => Promise<T[]>
  selectedMember: T | null
  onSelect: (member: T) => void
  onClear?: () => void
  formatError?: (error: unknown) => string
  emptyDescription?: string
}

/**
 * Bộ tìm kiếm và chọn hội viên dùng chung tại quầy cho M-05 (đặt lớp hộ) và M-06 (buổi PT hội viên).
 */
export function StaffMemberLookup<T extends StaffLookupMember = StaffLookupMember>({
  searchMembers,
  selectedMember,
  onSelect,
  onClear,
  formatError = errorMessage,
  emptyDescription = 'Không tìm thấy hội viên phù hợp trong chi nhánh.',
}: StaffMemberLookupProps<T>) {
  const [keyword, setKeyword] = useState('')
  const [results, setResults] = useState<T[]>([])
  const [searched, setSearched] = useState(false)
  const [searching, setSearching] = useState(false)
  const [searchError, setSearchError] = useState<string>()

  async function handleSearch(event: FormEvent) {
    event.preventDefault()
    if (searching) return
    setSearching(true)
    setSearchError(undefined)
    try {
      const rows = await searchMembers(keyword.trim())
      setResults(rows)
      setSearched(true)
    } catch (error) {
      setSearchError(formatError(error))
    } finally {
      setSearching(false)
    }
  }

  return (
    <Card title="Tìm hội viên" size="small" style={{ marginBottom: 16 }}>
      <form className="feature-filters" onSubmit={(e) => void handleSearch(e)}>
        <div className="feature-filter">
          <label htmlFor="staff-member-search">Tìm hội viên</label>
          <Input
            id="staff-member-search"
            placeholder="Mã HV (vd HV000001), SĐT hoặc họ tên"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
          />
        </div>
        <Button type="primary" htmlType="submit" loading={searching}>
          Tìm hội viên
        </Button>
      </form>

      {searchError && (
        <Alert type="error" showIcon title={searchError} style={{ marginBottom: 12 }} />
      )}

      {selectedMember && (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 12 }}
          title={
            <span>
              Đang thao tác cho: <strong>{selectedMember.fullName}</strong> (
              {selectedMember.memberCode}) · SĐT {selectedMember.phone}
              {selectedMember.isVisitingMember ? ' · Gói toàn chuỗi' : ''}
            </span>
          }
          action={
            onClear && (
              <Button size="small" onClick={onClear}>
                Bỏ chọn
              </Button>
            )
          }
        />
      )}

      {searched && !results.length && !searchError && (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={emptyDescription} />
      )}

      {results.length > 0 && (
        <Space orientation="vertical" style={{ width: '100%' }} size="small">
          {results.map((member) => {
            const isSelected = selectedMember?.id === member.id
            return (
              <div
                key={member.id}
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 8,
                  padding: '8px 12px',
                  border: '1px solid #f0f0f0',
                  borderRadius: 8,
                }}
              >
                <div>
                  <Typography.Text strong>{member.fullName}</Typography.Text>{' '}
                  <Typography.Text type="secondary">
                    · {member.memberCode} · {member.phone}
                  </Typography.Text>{' '}
                  <Tag color={member.status === 'ACTIVE' ? 'green' : 'default'}>
                    {member.status === 'ACTIVE' ? 'Hoạt động' : 'Ngừng hoạt động'}
                  </Tag>
                  {member.isVisitingMember && <Tag color="blue">Gói toàn chuỗi</Tag>}
                </div>
                <Button
                  size="small"
                  type={isSelected ? 'primary' : 'default'}
                  aria-label={`Chọn ${member.fullName}`}
                  onClick={() => onSelect(member)}
                >
                  {isSelected ? 'Đang chọn' : 'Chọn'}
                </Button>
              </div>
            )
          })}
        </Space>
      )}
    </Card>
  )
}
