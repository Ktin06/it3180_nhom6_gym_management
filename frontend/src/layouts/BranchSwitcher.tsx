import { Button } from 'antd'
import { useSelectedBranch } from '../hooks/useSelectedBranch'
import './branch-switcher.css'

export function BranchSwitcher() {
  const { branchId, branch, branches, owner, loading, error, reload, selectBranch } =
    useSelectedBranch()
  return (
    <div className="branch-switcher">
      {owner && (
        <select
          aria-label="Chi nhánh đang xem"
          style={{ width: '100%', minWidth: 0 }}
          value={branchId ?? ''}
          disabled={loading || (Boolean(error) && !branches.length)}
          onChange={(event) => selectBranch(event.target.value ? Number(event.target.value) : null)}
        >
          <option value="">Toàn chuỗi</option>
          {branches.map((item) => (
            <option key={item.id} value={item.id}>
              {item.status === 'INACTIVE'
                ? `${item.code} · Ngừng hoạt động · ${item.name}`
                : `${item.name} (${item.code})`}
            </option>
          ))}
        </select>
      )}
      {!owner && branch && (
        <span>
          {branch.name} ({branch.code})
        </span>
      )}
      {Boolean(error) && (
        <Button size="small" onClick={reload}>
          Tải lại chi nhánh
        </Button>
      )}
    </div>
  )
}
