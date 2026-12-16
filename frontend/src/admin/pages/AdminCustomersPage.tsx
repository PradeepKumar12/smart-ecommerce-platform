import { useCallback, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import { getCustomers, setCustomerEnabled, type AdminUser } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import ConfirmDialog from '../components/ConfirmDialog'
import usePagedAdminData from '../hooks/usePagedAdminData'

const PAGE_SIZE = 20

export default function AdminCustomersPage() {
  const [page, setPage] = useState(0)
  const [target, setTarget] = useState<AdminUser | null>(null)
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState('')
  const loadPage = useCallback(() => getCustomers({ page, size: PAGE_SIZE }), [page])
  const table = usePagedAdminData(loadPage)

  async function updateStatus() {
    if (!target) return
    setSaving(true)
    setActionError('')
    try {
      await setCustomerEnabled(target.id, !target.enabled)
      setTarget(null)
      table.refresh()
    } catch (error) {
      setActionError(getErrorMessage(error, 'Unable to update customer status.'))
    } finally {
      setSaving(false)
    }
  }

  const columns: AdminColumn<AdminUser>[] = [
    { key: 'name', header: 'Customer', render: (user) => `${user.firstName} ${user.lastName}` },
    { key: 'email', header: 'Email', render: (user) => user.email },
    { key: 'created', header: 'Joined', render: (user) => new Date(user.createdAt).toLocaleDateString() },
    { key: 'status', header: 'Status', render: (user) => <StatusBadge active={user.enabled} /> },
    {
      key: 'action',
      header: 'Action',
      render: (user) => (
        <Button className="button-outline button-small" type="button" onClick={() => setTarget(user)}>
          {user.enabled ? 'Disable' : 'Enable'}
        </Button>
      ),
    },
  ]

  return (
    <div className="admin-page">
      <PageHeading eyebrow="CUSTOMER ACCOUNTS" title="Customers" description="Review accounts and control access." />
      {actionError && <p className="admin-action-error" role="alert">{actionError}</p>}
      <AdminDataTable
        data={table.data}
        columns={columns}
        loading={table.loading}
        error={table.error}
        onRetry={table.refresh}
        onPageChange={setPage}
      />
      {target && (
        <ConfirmDialog
          title={`${target.enabled ? 'Disable' : 'Enable'} customer account?`}
          message={`${target.firstName} ${target.lastName} (${target.email}) will ${target.enabled ? 'no longer be able to sign in' : 'be able to sign in again'}.`}
          confirmLabel={target.enabled ? 'Disable account' : 'Enable account'}
          busy={saving}
          onCancel={() => setTarget(null)}
          onConfirm={updateStatus}
        />
      )}
    </div>
  )
}

export function StatusBadge({ active }: { active: boolean }) {
  return <span className={`admin-status ${active ? 'is-active' : 'is-inactive'}`}>{active ? 'Active' : 'Disabled'}</span>
}

export function PageHeading({ eyebrow, title, description }: { eyebrow: string; title: string; description?: string }) {
  return (
    <div className="admin-page-heading">
      <div>
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        {description && <p className="muted">{description}</p>}
      </div>
    </div>
  )
}
