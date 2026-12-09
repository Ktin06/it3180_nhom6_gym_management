import { Button } from 'antd'
import { useSelectedBranch } from '../hooks/useSelectedBranch'
import './branch-switcher.css'

export function BranchSwitcher() {
  const { branchId, branch, branches, owner, loading, error, reload, selectBranch } =
    useSelectedBranch()
  const hasError = Boolean(error)
  const emptyLabel = loading ? 'Đang tải chi nhánh…' : 'Toàn chuỗi'
  return (
    <div className="branch-switcher">
      {owner && (
        <select
          aria-label="Chi nhánh đang xem"
          style={{ width: '100%', minWidth: 0 }}
          value={branchId ?? ''}
          disabled={loading || (hasError && !branches.length)}
          onChange={(event) => selectBranch(event.target.value ? Number(event.target.value) : null)}
        >
          <option value="">{loading && hasError ? 'Không tải được chi nhánh' : emptyLabel}</option>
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
      {hasError && (
        <Button size="small" onClick={reload}>
          Tải lại chi nhánh
        </Button>
      )}
    </div>
  )
}
