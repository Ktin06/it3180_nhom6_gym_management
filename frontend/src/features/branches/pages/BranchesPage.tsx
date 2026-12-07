import { Alert, Button, Card, Empty, Modal, Skeleton, Space, Tag } from 'antd'
import { useRef, useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { errorMessage } from '../../../services/api-error'
import type { Status } from '../../../services/list-types'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { branchesApi } from '../api/branches-api'
import { BranchFormModal } from '../components/BranchFormModal'
import { DeactivateBranchDialog } from '../components/DeactivateBranchDialog'
import type { Branch } from '../types/branch'
import '../branches.css'

export function BranchesPage() {
  const { user } = useAuth()
  return user?.role === 'SUPER_ADMIN' ? (
    <BranchManagement />
  ) : (
    <Alert type="error" title="Chỉ chủ chuỗi được quản lý chi nhánh." />
  )
}

function BranchManagement() {
  const list = useRemoteQuery<Status | undefined, Branch[]>(branchesApi.list, undefined)
  const { reload: refreshHeader } = useSelectedBranch()
  const [editing, setEditing] = useState<Branch | null>()
  const [toggling, setToggling] = useState<Branch>()
  const [notice, setNotice] = useState<string>()
  const [statusError, setStatusError] = useState<string>()
  const [pending, setPending] = useState(false)
  const inFlight = useRef(false)

  function saved(text: string) {
    setNotice(text)
    setEditing(undefined)
    setToggling(undefined)
    list.reload()
    refreshHeader()
  }

  async function confirmStatus() {
    if (!toggling || inFlight.current) return
    inFlight.current = true
    setPending(true)
    setStatusError(undefined)
    try {
      if (toggling.status === 'ACTIVE') {
        await branchesApi.deactivate(toggling.id)
        saved(`Đã ngừng chi nhánh ${toggling.code}.`)
      } else {
        await branchesApi.activate(toggling.id)
        saved(`Đã mở lại chi nhánh ${toggling.code}.`)
      }
    } catch (cause) {
      setStatusError(errorMessage(cause))
    } finally {
      inFlight.current = false
      setPending(false)
    }
  }

  return (
    <section className="branch-management" aria-labelledby="branches-heading">
      <header>
        <h2 id="branches-heading">Chi nhánh</h2>
        <Button type="primary" onClick={() => setEditing(null)}>
          Thêm chi nhánh
        </Button>
      </header>
      {notice && <Alert type="success" showIcon title={notice} />}
      <Card>
        <div className="branch-list-controls">
          <label>
            Trạng thái
            <select
              aria-label="Trạng thái"
              value={list.query ?? ''}
              onChange={(event) =>
                list.changeQuery((event.target.value || undefined) as Status | undefined)
              }
            >
              <option value="">Tất cả</option>
              <option value="ACTIVE">Đang hoạt động</option>
              <option value="INACTIVE">Ngừng hoạt động</option>
            </select>
          </label>
          <Button onClick={list.reload}>Tải lại</Button>
        </div>
        {list.loading && <Skeleton active />}
        {Boolean(list.error) && (
          <Alert
            type="error"
            showIcon
            title={errorMessage(list.error)}
            action={<Button onClick={list.reload}>Thử lại</Button>}
          />
        )}
        {list.data?.length === 0 && <Empty description="Không có chi nhánh phù hợp." />}
        {Boolean(list.data?.length) && (
          <table className="branch-list" aria-label="Danh sách chi nhánh" role="table">
            <thead role="rowgroup">
              <tr role="row">
                {[
                  'Chi nhánh',
                  'Liên hệ',
                  'Giờ hoạt động',
                  'Sức chứa',
                  'Trạng thái',
                  'Thao tác',
                ].map((label) => (
                  <th key={label} scope="col" role="columnheader">
                    {label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody role="rowgroup">
              {list.data?.map((branch) => {
                const isDefault = branch.isDefault || branch.code === 'CN01'
                const active = branch.status === 'ACTIVE'
                return (
                  <tr key={branch.id} role="row">
                    <th scope="row" role="rowheader">
                      {branch.name} <small>{branch.code}</small>
                      {isDefault && <Tag color="blue">Mặc định</Tag>}
                    </th>
                    <td role="cell" data-label="Liên hệ">
                      {branch.address ?? '—'}
                      {branch.phone && <small>{branch.phone}</small>}
                    </td>
                    <td role="cell" data-label="Giờ hoạt động">
                      {branch.openTime} – {branch.closeTime}
                    </td>
                    <td role="cell" data-label="Sức chứa">
                      {branch.capacity ?? '—'}
                    </td>
                    <td role="cell" data-label="Trạng thái">
                      <Tag color={active ? 'green' : 'default'}>
                        {active ? 'Đang hoạt động' : 'Ngừng hoạt động'}
                      </Tag>
                    </td>
                    <td role="cell" data-label="Thao tác">
                      <Space wrap>
                        <Button size="small" onClick={() => setEditing(branch)}>
                          Sửa
                        </Button>
                        {(!active || !isDefault) && (
                          <Button
                            size="small"
                            danger={active}
                            onClick={() => {
                              setStatusError(undefined)
                              setToggling(branch)
                            }}
                          >
                            {active ? 'Ngừng' : 'Mở lại'}
                          </Button>
                        )}
                      </Space>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </Card>
      {editing !== undefined && (
        <BranchFormModal
          key={editing?.id ?? 'new'}
          branch={editing}
          onClose={() => setEditing(undefined)}
          onSaved={(branch) => saved(`Đã lưu chi nhánh ${branch.code}.`)}
        />
      )}
      {toggling?.status === 'ACTIVE' && (
        <DeactivateBranchDialog
          key={toggling.id}
          branch={toggling}
          pending={pending}
          error={statusError}
          onClose={() => setToggling(undefined)}
          onConfirm={() => void confirmStatus()}
        />
      )}
      {toggling?.status === 'INACTIVE' && (
        <Modal
          open
          title={`Mở lại chi nhánh ${toggling.code}`}
          okText="Xác nhận mở lại"
          cancelText="Hủy"
          onOk={() => void confirmStatus()}
          onCancel={() => {
            if (!pending) setToggling(undefined)
          }}
          confirmLoading={pending}
          cancelButtonProps={{ disabled: pending }}
          closable={!pending}
        >
          <p>Nhân viên có thể tiếp tục phục vụ tại {toggling.name}.</p>
          {statusError && <Alert type="error" showIcon title={statusError} />}
        </Modal>
      )}
    </section>
  )
}
