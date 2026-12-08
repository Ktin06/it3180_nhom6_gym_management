import { Alert, Button, Tabs } from 'antd'
import { useState } from 'react'
import { useAuth } from '../../../auth/useAuth'
import '../../../components/feature-pages.css'
import { errorMessage } from '../../../services/api-error'
import { useRemoteQuery } from '../../../services/use-remote-query'
import { dashboardApi } from '../../dashboard/api/dashboard'
import { EquipmentTable } from '../components/EquipmentTable'
import { MaintenanceSchedule } from '../components/MaintenanceSchedule'
import '../equipment.css'

const noBranches = async () => []

export function EquipmentPage() {
  const { user } = useAuth()
  const owner = user?.role === 'SUPER_ADMIN'
  const canManage = owner || user?.role === 'BRANCH_MANAGER'
  const branches = useRemoteQuery(owner ? dashboardApi.branches : noBranches, undefined)
  const [branchId, setBranchId] = useState<number>()

  return (
    <section className="feature-page equipment-page" aria-labelledby="equipment-heading">
      <header className="feature-heading">
        <h2 id="equipment-heading">Thiết bị và bảo trì</h2>
        {owner && (
          <label className="equipment-branch">
            Chi nhánh
            <select
              value={branchId ?? ''}
              disabled={branches.loading || Boolean(branches.error)}
              onChange={(event) => setBranchId(Number(event.target.value) || undefined)}
            >
              <option value="">Toàn chuỗi</option>
              {branches.data?.map((branch) => (
                <option key={branch.id} value={branch.id}>
                  {branch.name}
                </option>
              ))}
            </select>
          </label>
        )}
      </header>
      {Boolean(branches.error) && (
        <Alert
          className="equipment-notice"
          type="warning"
          title={errorMessage(branches.error)}
          action={
            <Button size="small" onClick={branches.reload}>
              Tải lại chi nhánh
            </Button>
          }
        />
      )}
      <Tabs
        destroyOnHidden
        items={[
          {
            key: 'equipment',
            label: 'Thiết bị',
            children: (
              <EquipmentTable
                key={branchId ?? 'all'}
                branchId={branchId}
                branches={branches.data ?? []}
                owner={owner}
                canManage={canManage}
              />
            ),
          },
          {
            key: 'maintenance',
            label: 'Lịch bảo trì',
            children: (
              <MaintenanceSchedule
                key={branchId ?? 'all'}
                branchId={branchId}
                canManage={canManage}
              />
            ),
          },
        ]}
      />
    </section>
  )
}
