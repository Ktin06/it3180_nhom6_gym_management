import {
  Alert,
  Button,
  Card,
  Empty,
  Input,
  Modal,
  Popconfirm,
  Skeleton,
  Space,
  Tabs,
  Tag,
  Typography,
} from 'antd'
import { useCallback, useContext, useEffect, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import type { Role } from '../../../auth/roles'
import '../../../components/feature-pages.css'
import { StaffMemberLookup } from '../../../components/StaffMemberLookup'
import type { MemberSummary } from '../../members/types/member'
import { staffPtApi, type StaffPtSessionsGateway } from '../api/staff-pt-api'
import { trainerApiDetailMessage } from '../api/trainer-api'
import { formatVnDateFromUtc, formatVnTime } from '../trainer-time'
import type {
  PtSessionCompletionDto,
  PtSessionListItemDto,
  PtSessionStatus,
} from '../types/trainer'
import '../trainer.css'

export interface StaffPtSessionsPageProps {
  api?: StaffPtSessionsGateway
  role?: Role
}

const STATUS_META: Record<PtSessionStatus, { label: string; color: string }> = {
  BOOKED: { label: 'Đã đặt', color: 'blue' },
  DONE: { label: 'Đã diễn ra', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'default' },
  NO_SHOW: { label: 'Hội viên vắng', color: 'orange' },
}

const MEMBERSHIP_STATUS_LABELS: Record<string, string> = {
  ACTIVE: 'Đang hoạt động',
  EXPIRED: 'Hết hạn',
  FROZEN: 'Đang bảo lưu',
  PENDING: 'Chờ thanh toán',
  UPCOMING: 'Chưa đến ngày bắt đầu',
  CANCELLED: 'Đã hủy',
  TRANSFERRED: 'Đã chuyển nhượng',
}

function formatCompletionFeedback(result: PtSessionCompletionDto): string {
  const actionText =
    result.status === 'DONE'
      ? 'Đã xác nhận buổi PT diễn ra'
      : 'Đã ghi nhận hội viên vắng mặt (vẫn trừ 1 buổi, không tính hoa hồng)'
  const statusLabel = MEMBERSHIP_STATUS_LABELS[result.membershipStatus] ?? result.membershipStatus
  const remainText = `Còn ${result.remainingSessions} buổi (${statusLabel}).`
  const activatedText =
    result.activatedMembershipId !== null
      ? ` Gói nối tiếp #${result.activatedMembershipId} đã được kích hoạt.`
      : ''
  return `${actionText}. ${remainText}${activatedText}`
}

/**
 * Màn hình M-06 `/pt/buoi-tap-hoi-vien` (F9):
 * - Lễ tân và Quản lý: tìm hội viên, xem danh sách buổi PT và hủy hộ (quản lý bắt buộc nhập lý do).
 * - Chỉ Quản lý chi nhánh: tab "Buổi PT chưa xác nhận" xử lý buổi quá 23:59 ngày tập (BR-F9.19).
 */
export function StaffPtSessionsPage({
  api = staffPtApi,
  role: roleProp,
}: StaffPtSessionsPageProps = {}) {
  const auth = useContext(AuthContext)
  const role: Role | undefined = roleProp ?? auth?.user?.role
  const isManager = role === 'BRANCH_MANAGER'

  const [activeTab, setActiveTab] = useState<'member' | 'overdue'>('member')
  const [selectedMember, setSelectedMember] = useState<MemberSummary | null>(null)
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [appliedRange, setAppliedRange] = useState<{ from?: string; to?: string }>({})

  const [memberSessionsState, setMemberSessionsState] = useState<{
    key: string
    items?: PtSessionListItemDto[]
    error?: unknown
  }>()
  const [memberReloadNonce, setMemberReloadNonce] = useState(0)

  const [overdueState, setOverdueState] = useState<{
    nonce: number
    items?: PtSessionListItemDto[]
    error?: unknown
  }>()
  const [overdueReloadNonce, setOverdueReloadNonce] = useState(0)

  const [pendingActionKey, setPendingActionKey] = useState<string>()
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string }>()

  const [cancelTarget, setCancelTarget] = useState<PtSessionListItemDto | null>(null)
  const [cancelReason, setCancelReason] = useState('')
  const [cancelReasonError, setCancelReasonError] = useState<string>()

  const memberReqKey = selectedMember
    ? JSON.stringify({
        memberId: selectedMember.id,
        from: appliedRange.from ?? '',
        to: appliedRange.to ?? '',
        nonce: memberReloadNonce,
      })
    : undefined

  useEffect(() => {
    if (!selectedMember || !memberReqKey) return
    let active = true
    const query = {
      ...(appliedRange.from ? { from: appliedRange.from } : {}),
      ...(appliedRange.to ? { to: appliedRange.to } : {}),
    }
    api.listMemberPtSessions(selectedMember.id, query).then(
      (items) => active && setMemberSessionsState({ key: memberReqKey, items }),
      (error: unknown) => active && setMemberSessionsState({ key: memberReqKey, error }),
    )
    return () => {
      active = false
    }
  }, [api, appliedRange.from, appliedRange.to, memberReqKey, selectedMember])

  useEffect(() => {
    if (!isManager || activeTab !== 'overdue') return
    let active = true
    api.listOverduePtSessions().then(
      (items) => active && setOverdueState({ nonce: overdueReloadNonce, items }),
      (error: unknown) => active && setOverdueState({ nonce: overdueReloadNonce, error }),
    )
    return () => {
      active = false
    }
  }, [activeTab, api, isManager, overdueReloadNonce])

  const currentMemberResult =
    memberReqKey && memberSessionsState?.key === memberReqKey ? memberSessionsState : undefined
  const memberLoading = Boolean(memberReqKey && !currentMemberResult)

  const currentOverdueResult =
    isManager && activeTab === 'overdue' && overdueState?.nonce === overdueReloadNonce
      ? overdueState
      : undefined
  const overdueLoading = isManager && activeTab === 'overdue' && !currentOverdueResult

  const handleApplyRange = useCallback(() => {
    setFeedback(undefined)
    setAppliedRange({
      from: fromDate || undefined,
      to: toDate || undefined,
    })
    setMemberReloadNonce((n) => n + 1)
  }, [fromDate, toDate])

  async function performCancel(sessionId: number, reason?: string) {
    setPendingActionKey(`cancel-${sessionId}`)
    setFeedback(undefined)
    try {
      await (reason !== undefined
        ? api.cancelPtSession(sessionId, reason)
        : api.cancelPtSession(sessionId))
      setFeedback({ type: 'success', text: `Đã hủy buổi PT #${sessionId}.` })
      setCancelTarget(null)
      setCancelReason('')
      setCancelReasonError(undefined)
      setMemberReloadNonce((n) => n + 1)
    } catch (error) {
      const msg = trainerApiDetailMessage(error)
      setFeedback({ type: 'error', text: msg })
      setCancelReasonError(msg)
    } finally {
      setPendingActionKey(undefined)
    }
  }

  async function handleManagerCancelSubmit() {
    if (!cancelTarget) return
    const trimmed = cancelReason.trim()
    if (!trimmed) {
      setCancelReasonError('Vui lòng nhập lý do hủy buổi PT.')
      return
    }
    setCancelReasonError(undefined)
    await performCancel(cancelTarget.id, trimmed)
  }

  async function handleOverdueOutcome(session: PtSessionListItemDto, kind: 'confirm' | 'no-show') {
    setPendingActionKey(`${kind}-${session.id}`)
    setFeedback(undefined)
    try {
      const res =
        kind === 'confirm'
          ? await api.confirmPtSession(session.id)
          : await api.noShowPtSession(session.id)
      setFeedback({ type: 'success', text: formatCompletionFeedback(res) })
      setOverdueReloadNonce((n) => n + 1)
    } catch (error) {
      setFeedback({ type: 'error', text: trainerApiDetailMessage(error) })
      setOverdueReloadNonce((n) => n + 1)
    } finally {
      setPendingActionKey(undefined)
    }
  }

  const memberTabContent = (
    <div>
      <StaffMemberLookup
        searchMembers={api.searchMembers}
        selectedMember={selectedMember}
        onSelect={(member) => {
          setSelectedMember(member)
          setFeedback(undefined)
        }}
        onClear={() => setSelectedMember(null)}
        formatError={trainerApiDetailMessage}
      />

      {selectedMember && (
        <Card title={`Buổi PT của ${selectedMember.fullName}`} size="small">
          <div className="feature-filters">
            <div className="feature-filter">
              <label htmlFor="pt-member-from">Từ ngày</label>
              <Input
                id="pt-member-from"
                type="date"
                value={fromDate}
                onChange={(e) => setFromDate(e.target.value)}
              />
            </div>
            <div className="feature-filter">
              <label htmlFor="pt-member-to">Đến ngày</label>
              <Input
                id="pt-member-to"
                type="date"
                value={toDate}
                onChange={(e) => setToDate(e.target.value)}
              />
            </div>
            <Button type="primary" onClick={handleApplyRange}>
              Lọc
            </Button>
            <Button onClick={() => setMemberReloadNonce((n) => n + 1)}>Tải lại</Button>
          </div>

          {memberLoading ? (
            <Skeleton active paragraph={{ rows: 3 }} />
          ) : currentMemberResult?.error ? (
            <Alert
              type="error"
              showIcon
              title={trainerApiDetailMessage(currentMemberResult.error)}
            />
          ) : !currentMemberResult?.items?.length ? (
            <Empty description="Hội viên chưa có buổi PT nào phù hợp." />
          ) : (
            <Space orientation="vertical" style={{ width: '100%' }} size="small">
              {currentMemberResult.items.map((item) => {
                const statusInfo = STATUS_META[item.status]
                return (
                  <Card key={item.id} size="small">
                    <div
                      style={{
                        display: 'flex',
                        flexWrap: 'wrap',
                        justifyContent: 'space-between',
                        gap: 12,
                        alignItems: 'center',
                      }}
                    >
                      <div>
                        <Typography.Text strong>
                          {formatVnDateFromUtc(item.startAt)} · {formatVnTime(item.startAt)}–
                          {formatVnTime(item.endAt)}
                        </Typography.Text>{' '}
                        <Tag color={statusInfo.color}>{statusInfo.label}</Tag>
                        <div>
                          Huấn luyện viên: <strong>{item.trainerName}</strong> ({item.trainerCode})
                          {item.note && (
                            <Typography.Text type="secondary"> · {item.note}</Typography.Text>
                          )}
                        </div>
                      </div>

                      {item.status === 'BOOKED' &&
                        (isManager ? (
                          <Button
                            danger
                            aria-label={`Hủy hộ buổi PT #${item.id}`}
                            disabled={pendingActionKey !== undefined}
                            onClick={() => {
                              setCancelTarget(item)
                              setCancelReason('')
                              setCancelReasonError(undefined)
                            }}
                          >
                            Hủy hộ
                          </Button>
                        ) : (
                          <Popconfirm
                            title="Xác nhận hủy hộ buổi PT?"
                            description="Lễ tân hủy theo quy tắc thời gian tối thiểu trước giờ tập."
                            okText="Xác nhận hủy"
                            cancelText="Giữ lại"
                            okButtonProps={{ danger: true }}
                            onConfirm={() => void performCancel(item.id)}
                          >
                            <Button
                              danger
                              aria-label={`Hủy hộ buổi PT #${item.id}`}
                              loading={pendingActionKey === `cancel-${item.id}`}
                              disabled={pendingActionKey !== undefined}
                            >
                              Hủy hộ
                            </Button>
                          </Popconfirm>
                        ))}
                    </div>
                  </Card>
                )
              })}
            </Space>
          )}
        </Card>
      )}
    </div>
  )

  const overdueTabContent = isManager ? (
    <Card
      title="Danh sách buổi PT quá hạn chưa xác nhận (chi nhánh)"
      size="small"
      extra={<Button onClick={() => setOverdueReloadNonce((n) => n + 1)}>Tải lại</Button>}
    >
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 12 }}
        title="Các buổi đã qua 23:59 ngày tập mà huấn luyện viên chưa xác nhận"
        description="Quản lý chi nhánh xác nhận buổi đã diễn ra hoặc ghi hội viên vắng mặt; thao tác được lưu vào nhật ký hệ thống."
      />
      {overdueLoading ? (
        <Skeleton active paragraph={{ rows: 3 }} />
      ) : currentOverdueResult?.error ? (
        <Alert type="error" showIcon title={trainerApiDetailMessage(currentOverdueResult.error)} />
      ) : !currentOverdueResult?.items?.length ? (
        <Empty description="Không có buổi PT quá hạn chưa xác nhận." />
      ) : (
        <Space orientation="vertical" style={{ width: '100%' }} size="small">
          {currentOverdueResult.items.map((item) => (
            <Card key={item.id} size="small">
              <div
                style={{
                  display: 'flex',
                  flexWrap: 'wrap',
                  justifyContent: 'space-between',
                  gap: 12,
                  alignItems: 'center',
                }}
              >
                <div>
                  <Typography.Text strong>
                    {formatVnDateFromUtc(item.startAt)} · {formatVnTime(item.startAt)}–
                    {formatVnTime(item.endAt)}
                  </Typography.Text>
                  <div>
                    Hội viên: <strong>{item.memberName}</strong> ({item.memberCode}) · PT:{' '}
                    <strong>{item.trainerName}</strong> ({item.trainerCode})
                  </div>
                  {item.note && <Typography.Text type="secondary">{item.note}</Typography.Text>}
                </div>

                <Space wrap>
                  <Popconfirm
                    title="Xác nhận buổi PT đã diễn ra?"
                    description="Gói của hội viên bị trừ 1 buổi."
                    okText="Xác nhận"
                    cancelText="Không"
                    onConfirm={() => void handleOverdueOutcome(item, 'confirm')}
                  >
                    <Button
                      type="primary"
                      loading={pendingActionKey === `confirm-${item.id}`}
                      disabled={pendingActionKey !== undefined}
                    >
                      Đã diễn ra
                    </Button>
                  </Popconfirm>
                  <Popconfirm
                    title="Ghi hội viên vắng mặt?"
                    description="Gói vẫn bị trừ 1 buổi, không tính hoa hồng."
                    okText="Ghi vắng"
                    cancelText="Không"
                    onConfirm={() => void handleOverdueOutcome(item, 'no-show')}
                  >
                    <Button
                      danger
                      loading={pendingActionKey === `no-show-${item.id}`}
                      disabled={pendingActionKey !== undefined}
                    >
                      Hội viên vắng
                    </Button>
                  </Popconfirm>
                </Space>
              </div>
            </Card>
          ))}
        </Space>
      )}
    </Card>
  ) : null

  return (
    <section className="feature-page" aria-labelledby="staff-pt-heading">
      <div className="feature-heading">
        <div>
          <Typography.Title level={2} id="staff-pt-heading" style={{ marginBottom: 4 }}>
            Quản lý buổi PT hội viên
          </Typography.Title>
          <Typography.Text type="secondary">
            Tra cứu, hủy hộ buổi PT và xử lý các buổi quá hạn xác nhận
          </Typography.Text>
        </div>
      </div>

      {feedback && (
        <Alert
          type={feedback.type}
          showIcon
          title={feedback.text}
          closable
          onClose={() => setFeedback(undefined)}
          style={{ marginBottom: 16 }}
        />
      )}

      <div className="feature-content">
        <Tabs
          activeKey={activeTab}
          onChange={(key) => {
            setActiveTab(key as 'member' | 'overdue')
            setFeedback(undefined)
          }}
          items={[
            {
              key: 'member',
              label: 'Buổi PT của hội viên',
              children: memberTabContent,
            },
            ...(isManager
              ? [
                  {
                    key: 'overdue',
                    label: 'Buổi PT chưa xác nhận',
                    children: overdueTabContent,
                  },
                ]
              : []),
          ]}
        />
      </div>

      <Modal
        open={cancelTarget !== null}
        title="Hủy buổi PT hộ hội viên"
        onCancel={() => setCancelTarget(null)}
        mask={{ closable: true }}
        footer={
          <Space>
            <Button onClick={() => setCancelTarget(null)}>Đóng</Button>
            <Button
              type="primary"
              danger
              loading={Boolean(cancelTarget && pendingActionKey === `cancel-${cancelTarget.id}`)}
              onClick={() => void handleManagerCancelSubmit()}
            >
              Xác nhận hủy buổi PT
            </Button>
          </Space>
        }
      >
        <div className="feature-filter">
          <label htmlFor="pt-cancel-reason">Lý do hủy</label>
          <Input.TextArea
            id="pt-cancel-reason"
            rows={3}
            maxLength={500}
            value={cancelReason}
            onChange={(e) => setCancelReason(e.target.value)}
            placeholder="Nhập lý do hủy buổi PT (bắt buộc với quản lý chi nhánh)"
          />
        </div>
        {cancelReasonError && (
          <Alert type="error" showIcon title={cancelReasonError} style={{ marginTop: 12 }} />
        )}
      </Modal>
    </section>
  )
}
