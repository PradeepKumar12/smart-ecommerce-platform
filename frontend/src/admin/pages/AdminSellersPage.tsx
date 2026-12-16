import { useCallback, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import { getSellers, setSellerEnabled, type AdminSeller } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import ConfirmDialog from '../components/ConfirmDialog'
import usePagedAdminData from '../hooks/usePagedAdminData'
import { PageHeading, StatusBadge } from './AdminCustomersPage'

const PAGE_SIZE = 20

export default function AdminSellersPage() {
  const [page, setPage] = useState(0)
  const [target, setTarget] = useState<AdminSeller | null>(null)
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState('')
  const loadPage = useCallback(() => getSellers({ page, size: PAGE_SIZE }), [page])
  const table = usePagedAdminData(loadPage)

  async function updateStatus() {
    if (!target) return
    setSaving(true)
    setActionError('')
    try {
      await setSellerEnabled(target.userId, !target.enabled)
      setTarget(null)
      table.refresh()
    } catch (error) {
      setActionError(getErrorMessage(error, 'Unable to update seller status.'))
    } finally {
      setSaving(false)
    }
  }

  const columns: AdminColumn<AdminSeller>[] = [
    { key: 'store', header: 'Store', render: (seller) => seller.storeName },
    { key: 'email', header: 'Seller email', render: (seller) => seller.email },
    { key: 'status', header: 'Account', render: (seller) => <StatusBadge active={seller.enabled} /> },
    { key: 'approval', header: 'Seller status', render: (seller) => seller.status },
    {
      key: 'action',
      header: 'Action',
      render: (seller) => (
        <Button className="button-outline button-small" type="button" onClick={() => setTarget(seller)}>
          {seller.enabled ? 'Suspend' : 'Activate'}
        </Button>
      ),
    },
  ]

  return (
    <div className="admin-page">
      <PageHeading eyebrow="SELLER ACCOUNTS" title="Sellers" description="Review seller profiles and manage access." />
      {actionError && <p className="admin-action-error" role="alert">{actionError}</p>}
      <AdminDataTable data={table.data} columns={columns} loading={table.loading} error={table.error} onRetry={table.refresh} onPageChange={setPage} />
      {target && (
        <ConfirmDialog
          title={`${target.enabled ? 'Suspend' : 'Activate'} seller?`}
          message={`${target.storeName} (${target.email}) will ${target.enabled ? 'lose access to seller features' : 'regain access to seller features'}.`}
          confirmLabel={target.enabled ? 'Suspend seller' : 'Activate seller'}
          busy={saving}
          onCancel={() => setTarget(null)}
          onConfirm={updateStatus}
        />
      )}
    </div>
  )
}
