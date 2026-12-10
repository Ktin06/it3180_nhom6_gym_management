import { Skeleton, Tabs } from 'antd'
import { useAuth } from '../../../auth/useAuth'
import '../../../components/feature-pages.css'
import { useSelectedBranch } from '../../../hooks/useSelectedBranch'
import { EquipmentTable } from '../components/EquipmentTable'
import { MaintenanceSchedule } from '../components/MaintenanceSchedule'
import '../equipment.css'

export function EquipmentPage() {
  const { user } = useAuth()
  const owner = user?.role === 'SUPER_ADMIN'
  const canManage = owner || user?.role === 'BRANCH_MANAGER'
  const { branchId: selectedBranch, branches, loading } = useSelectedBranch()
  const branchId = owner ? (selectedBranch ?? undefined) : undefined

  return (
    <section className="feature-page equipment-page" aria-labelledby="equipment-heading">
      <header className="feature-heading">
        <h2 id="equipment-heading">Thiết bị và bảo trì</h2>
      </header>
      {owner && loading ? (
        <Skeleton active />
      ) : (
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
                  branches={branches}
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
      )}
    </section>
  )
}
