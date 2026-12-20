import { EditOutlined, PlusOutlined, ReloadOutlined, UserAddOutlined } from '@ant-design/icons'
import { Alert, App, Button, Input, Select, Space, Table, Tag } from 'antd'
import { useContext, useEffect, useRef, useState } from 'react'
import { AuthContext } from '../../../auth/AuthContext'
import { canManageMembers } from '../../../auth/roles'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import type { Status } from '../../../services/list-types'
import { errorMessage } from '../../../services/api-error'
import { DemoNotice } from '../../../components/DemoNotice'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { membersApi } from '../api/members'
import { MemberFormModal } from '../components/MemberFormModal'
import type { MemberDetail, MemberQuery, MembersGateway } from '../types/member'
import '../../../components/feature-pages.css'

const initialQuery: MemberQuery = { page: 0, size: 20 }

export function MembersPage({ api = membersApi }: { api?: MembersGateway }) {
  const { message } = App.useApp()
  const auth = useContext(AuthContext)
  const canManageAccount = canManageMembers(auth?.user?.role)
  const { branchId: selectedBranchId, owner: ownerFromBranch } = useSelectedBranch()
  const isOwner = auth?.user?.role === 'SUPER_ADMIN' || ownerFromBranch
  const effectiveBranchId = isOwner && selectedBranchId !== null ? selectedBranchId : undefined
  const list = useRemoteQuery(api.list, { ...initialQuery, branchId: effectiveBranchId })
  const [keyword, setKeyword] = useState('')
  const [editing, setEditing] = useState<MemberDetail | null>()
  const [openAccountForm, setOpenAccountForm] = useState(false)
  const [loadingId, setLoadingId] = useState<number>()
  const [editError, setEditError] = useState<{
    id: number
    withAccountForm: boolean
    message: string
  }>()
  const editRequest = useRef(0)
  const lastPage = list.data ? Math.max(0, list.data.totalPages - 1) : list.query.page
  const pageOutOfRange = list.query.page > lastPage
  const listLoading = list.loading || pageOutOfRange

  function applyQuery(update: Partial<MemberQuery>, search = keyword) {
    const normalized = search.trim() || undefined
    list.changeQuery({
      ...list.query,
      ...update,
      keyword: normalized,
      page: normalized !== list.query.keyword ? 0 : (update.page ?? list.query.page),
    })
  }

  useEffect(
    () => () => {
      editRequest.current += 1
    },
    [],
  )

  useEffect(() => {
    if (list.query.branchId !== effectiveBranchId) {
      list.changeQuery({ ...list.query, branchId: effectiveBranchId, page: 0 })
    }
  }, [effectiveBranchId, list])

  useEffect(() => {
    if (pageOutOfRange) list.changeQuery({ ...list.query, page: lastPage })
  }, [lastPage, list, pageOutOfRange])

  function closeEditor() {
    editRequest.current += 1
    setLoadingId(undefined)
    setOpenAccountForm(false)
    setEditing(undefined)
  }

  function addMember() {
    editRequest.current += 1
    setLoadingId(undefined)
    setEditError(undefined)
    setOpenAccountForm(false)
    setEditing(null)
  }

  async function edit(id: number, withAccountForm = false) {
    const request = ++editRequest.current
    setLoadingId(id)
    setEditError(undefined)
    try {
      const member = await api.detail(id)
      if (request === editRequest.current) {
        setOpenAccountForm(withAccountForm)
        setEditing(member)
      }
    } catch (cause) {
      if (request === editRequest.current) {
        setEditError({ id, withAccountForm, message: errorMessage(cause) })
      }
    } finally {
      if (request === editRequest.current) setLoadingId(undefined)
    }
  }

  return (
    <section className="feature-page" aria-labelledby="members-heading">
      <div className="feature-heading">
        <div>
          <h2 id="members-heading">Hồ sơ hội viên</h2>
          <p>Tra cứu và quản lý thông tin hội viên.</p>
        </div>
        <Button type="primary" icon={<PlusOutlined />} onClick={addMember}>
          Thêm hội viên
        </Button>
      </div>
      <DemoNotice />
      <div className="feature-content">
        <div className="feature-filters">
          <div className="feature-filter feature-search">
            <label htmlFor="member-search">Tìm hội viên</label>
            <Input.Search
              id="member-search"
              placeholder="Mã hội viên, số điện thoại hoặc đầu họ tên"
              allowClear
              value={keyword}
              onChange={(event) => setKeyword(event.target.value)}
              onSearch={(value) => applyQuery({ page: 0 }, value)}
              enterButton="Tìm"
            />
          </div>
          <div className="feature-filter">
            <label htmlFor="member-status">Trạng thái</label>
            <Select<Status | 'ALL'>
              id="member-status"
              value={list.query.status ?? 'ALL'}
              options={[
                { value: 'ALL', label: 'Tất cả trạng thái' },
                { value: 'ACTIVE', label: 'Đang hoạt động' },
                { value: 'INACTIVE', label: 'Ngừng hoạt động' },
              ]}
              onChange={(value) =>
                applyQuery({
                  status: value === 'ALL' ? undefined : value,
                  page: 0,
                })
              }
            />
          </div>
          <Button icon={<ReloadOutlined />} onClick={() => applyQuery({})}>
            Tải lại
          </Button>
        </div>
        {Boolean(list.error) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(list.error)}
            style={{ marginBottom: 16 }}
            action={
              <Button size="small" onClick={list.reload}>
                Thử lại
              </Button>
            }
          />
        )}
        {editError && (
          <Alert
            type="error"
            showIcon
            title={editError.message}
            style={{ marginBottom: 16 }}
            action={
              <Button
                size="small"
                onClick={() => void edit(editError.id, editError.withAccountForm)}
              >
                Thử lại
              </Button>
            }
          />
        )}
        <div aria-busy={listLoading}>
          <Table
            rowKey="id"
            loading={listLoading}
            dataSource={list.data?.content ?? []}
            locale={{
              emptyText: listLoading
                ? 'Đang tải hội viên…'
                : list.error
                  ? 'Chưa tải được dữ liệu.'
                  : 'Không có hội viên phù hợp.',
            }}
            scroll={{ x: 910 }}
            columns={[
              { title: 'Mã hội viên', dataIndex: 'memberCode', width: 130 },
              { title: 'Họ và tên', dataIndex: 'fullName', width: 200 },
              { title: 'Số điện thoại', dataIndex: 'phone', width: 140 },
              {
                title: 'Email',
                dataIndex: 'email',
                width: 200,
                render: (value: string | null) => value ?? 'Chưa có tài khoản',
              },
              {
                title: 'Trạng thái',
                dataIndex: 'status',
                width: 170,
                render: (status: string) => (
                  <Tag color={status === 'ACTIVE' ? 'green' : 'default'}>
                    {status === 'ACTIVE' ? 'Đang hoạt động' : 'Ngừng hoạt động'}
                  </Tag>
                ),
              },
              {
                title: 'Thao tác',
                key: 'actions',
                width: 150,
                fixed: 'right',
                render: (_, member) => (
                  <Space wrap size="small">
                    <Button
                      type="link"
                      icon={<EditOutlined />}
                      aria-label={`Sửa ${member.memberCode}`}
                      style={{ paddingInline: 4 }}
                      disabled={loadingId !== undefined}
                      loading={loadingId === member.id}
                      onClick={() => void edit(member.id)}
                    >
                      Sửa
                    </Button>
                    {canManageAccount && member.status === 'ACTIVE' && member.email === null && (
                      <Button
                        type="link"
                        icon={<UserAddOutlined />}
                        aria-label={`Tạo tài khoản ${member.memberCode}`}
                        style={{ paddingInline: 4 }}
                        disabled={loadingId !== undefined}
                        onClick={() => void edit(member.id, true)}
                      >
                        Tạo tài khoản
                      </Button>
                    )}
                  </Space>
                ),
              },
            ]}
            pagination={{
              current: list.query.page + 1,
              pageSize: list.query.size,
              total: list.data?.totalElements ?? 0,
              showSizeChanger: true,
              pageSizeOptions: [10, 20, 50, 100],
              showTotal: (total) => `${total} hội viên`,
              onChange: (page, size) =>
                applyQuery({
                  page: size !== list.query.size ? 0 : page - 1,
                  size,
                }),
            }}
          />
        </div>
      </div>
      {editing !== undefined && (
        <MemberFormModal
          key={editing?.id ?? 'new'}
          member={editing}
          api={api}
          initialAccountFormOpen={openAccountForm}
          onClose={closeEditor}
          onAccountCreated={list.reload}
          onSaved={() => {
            closeEditor()
            if (editing) list.reload()
            else list.changeQuery({ ...list.query, page: 0 })
            void message.success('Đã lưu hồ sơ hội viên.')
          }}
        />
      )}
    </section>
  )
}
