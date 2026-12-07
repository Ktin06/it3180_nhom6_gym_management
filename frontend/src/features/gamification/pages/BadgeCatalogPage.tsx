import { Button, Popconfirm, Select, Table, Tag, Typography } from 'antd'
import { useState } from 'react'
import { ClassQueryState } from '../../classes/ClassCalendar'
import {
  besideTrigger,
  rowState,
  useClassActions,
  useStampedList,
  type ClassActionsSnapshot,
  type RowKey,
} from '../../classes/class-actions'
import { ClassNotices } from '../../classes/components/ClassNotices'
import { gamificationApi } from '../api/gamification-api'
import { ruleText } from '../badge-meta'
import { BadgeFormModal } from '../components/BadgeFormModal'
import { BadgeIcon } from '../components/BadgeIcon'
import '../gamification.css'
import type { Badge, BadgeInput, BadgeStatus } from '../types/gamification'

const loadBadges = (status: BadgeStatus | undefined) => gamificationApi.badges(status)

/**
 * Câu server từ chối lần gửi làm từ chính form đang mở (có kết quả sau mốc `openedAt`). Lỗi của lần mở form trước
 * không dính sang form mới; nó vẫn còn ở câu báo trên trang.
 */
function formError(ledger: ClassActionsSnapshot, row: RowKey, openedAt: number) {
  if ((ledger.settled.get(row)?.revision ?? 0) <= openedAt) return undefined
  return ledger.notices.filter((notice) => notice.row === row && notice.type === 'error').at(-1)
    ?.text
}

/** M-19b: chủ chuỗi thêm, sửa, ngừng dùng và dùng lại huy hiệu. */
export function BadgeCatalogPage() {
  const { actions, ledger, busy } = useClassActions('badges')
  const list = useStampedList(loadBadges, undefined as BadgeStatus | undefined, ledger.revision)
  // `badge` rỗng là thêm mới; `openedAt` để chỉ hiện lỗi của chính lần mở này.
  const [form, setForm] = useState<{ badge?: Badge; openedAt: number } | null>(null)
  const badges = list.shown?.data
  // Chưa có danh sách nào thì không có gì để coi là cũ.
  const state = (row: RowKey) => rowState(ledger, row, list.shown?.revision ?? ledger.revision)
  const creating = state('new')
  const open = (badge?: Badge) => setForm({ badge, openedAt: ledger.revision })

  async function save(input: BadgeInput) {
    const target = form
    if (!target) return
    const id = target.badge?.id
    const { code, ...update } = input
    const saved = await actions.run({
      row: id ?? 'new',
      what: 'save',
      title: `Lượt ${id === undefined ? 'thêm' : 'sửa'} huy hiệu ${input.name}`,
      action: async () => {
        if (id === undefined) await gamificationApi.createBadge({ code, ...update })
        else await gamificationApi.updateBadge(id, update)
      },
      success: id === undefined ? 'Đã thêm huy hiệu.' : 'Đã lưu huy hiệu.',
    })
    // Chỉ đóng form vừa lưu; form khác mở trong lúc chờ vẫn giữ nguyên.
    if (saved) setForm((shown) => (shown === target ? null : shown))
  }

  function setStatus(badge: Badge, action: 'activate' | 'deactivate') {
    const stop = action === 'deactivate'
    void actions.run({
      row: badge.id,
      what: action,
      title: `Lượt ${stop ? 'ngừng dùng' : 'dùng lại'} huy hiệu ${badge.name}`,
      action: async () => {
        await gamificationApi.setBadgeStatus(badge.id, action)
      },
      success: stop ? 'Đã ngừng dùng huy hiệu.' : 'Đã dùng lại huy hiệu.',
      becomes: stop ? 'INACTIVE' : 'ACTIVE',
    })
  }

  const statusOf = (badge: Badge) =>
    (state(badge.id).becomes as BadgeStatus | undefined) ?? badge.status

  function rowActions(badge: Badge) {
    const { sending, locked } = state(badge.id)
    const toggle = statusOf(badge) === 'ACTIVE' ? 'deactivate' : 'activate'
    const toggleButton = (onClick?: () => void) => (
      <Button
        loading={sending === toggle}
        disabled={(busy || locked) && sending !== toggle}
        onClick={onClick}
      >
        {toggle === 'deactivate' ? 'Ngừng dùng' : 'Dùng lại'}
      </Button>
    )
    return (
      <div className="gamification-actions">
        <Button
          loading={sending === 'save'}
          disabled={locked && sending !== 'save'}
          onClick={() => open(badge)}
        >
          Sửa
        </Button>
        {toggle === 'deactivate' ? (
          <Popconfirm
            title="Ngừng dùng huy hiệu này?"
            description="Huy hiệu đã cấp vẫn giữ nguyên."
            okText="Xác nhận ngừng dùng"
            cancelText="Không"
            getPopupContainer={besideTrigger}
            disabled={busy || locked}
            onConfirm={() => setStatus(badge, 'deactivate')}
          >
            {toggleButton()}
          </Popconfirm>
        ) : (
          toggleButton(() => setStatus(badge, 'activate'))
        )}
      </div>
    )
  }

  // Form theo bản mới nhất của huy hiệu; không còn trong danh sách đang lọc thì dùng bản lúc mở.
  const latest = form?.badge && (badges?.find(({ id }) => id === form.badge?.id) ?? form.badge)
  const formRow = form?.badge?.id ?? 'new'

  return (
    <section className="gamification-page" aria-labelledby="badge-catalog-heading">
      <Typography.Title level={2} id="badge-catalog-heading">
        Danh mục huy hiệu
      </Typography.Title>
      <ClassNotices actions={actions} ledger={ledger} />
      <div className="gamification-actions">
        <Select
          id="badge-status-filter"
          aria-label="Trạng thái"
          size="large"
          style={{ minWidth: '10rem' }}
          value={list.query ?? ''}
          onChange={(status: BadgeStatus | '') => list.changeQuery(status || undefined)}
          options={[
            { value: '', label: 'Tất cả' },
            { value: 'ACTIVE', label: 'Đang dùng' },
            { value: 'INACTIVE', label: 'Ngừng dùng' },
          ]}
        />
        <Button
          type="primary"
          loading={creating.sending !== undefined}
          disabled={creating.locked && creating.sending === undefined}
          onClick={() => open()}
        >
          Thêm huy hiệu
        </Button>
      </div>
      <ClassQueryState {...list} empty={badges?.length === 0} emptyLabel="Không có huy hiệu nào." />
      {badges && badges.length > 0 && (
        <Table
          rowKey="id"
          dataSource={badges}
          pagination={false}
          scroll={{ x: 'max-content' }}
          columns={[
            {
              title: 'Huy hiệu',
              render: (_, badge) => (
                <span className="gamification-badge-heading">
                  <BadgeIcon icon={badge.icon} />
                  {badge.name}
                </span>
              ),
            },
            { title: 'Mã', dataIndex: 'code' },
            {
              title: 'Điều kiện',
              render: (_, badge) => ruleText(badge.ruleType, badge.threshold),
            },
            {
              title: 'Trạng thái',
              render: (_, badge) =>
                statusOf(badge) === 'ACTIVE' ? (
                  <Tag color="green">Đang dùng</Tag>
                ) : (
                  <Tag>Ngừng dùng</Tag>
                ),
            },
            { title: 'Đã đạt', dataIndex: 'earnedCount', align: 'right' },
            { title: 'Thao tác', render: (_, badge) => rowActions(badge) },
          ]}
        />
      )}
      {form && (
        <BadgeFormModal
          key={formRow}
          badge={latest}
          saving={state(formRow).sending === 'save'}
          blocked={busy || state(formRow).locked}
          serverError={formError(ledger, formRow, form.openedAt)}
          onSubmit={(input) => void save(input)}
          onClose={() => setForm(null)}
        />
      )}
    </section>
  )
}
