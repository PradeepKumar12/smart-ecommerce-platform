import { useCallback, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import { deleteProduct, getProducts, setProductActive, type AdminProduct } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import ConfirmDialog from '../components/ConfirmDialog'
import usePagedAdminData from '../hooks/usePagedAdminData'
import { PageHeading, StatusBadge } from './AdminCustomersPage'

const PAGE_SIZE = 20
const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

type ProductAction = 'toggle' | 'delete'

export default function AdminProductsPage() {
  const [page, setPage] = useState(0)
  const [target, setTarget] = useState<{ product: AdminProduct; action: ProductAction } | null>(null)
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState('')
  const loadPage = useCallback(() => getProducts({ page, size: PAGE_SIZE }), [page])
  const table = usePagedAdminData(loadPage)

  async function applyAction() {
    if (!target) return
    setSaving(true)
    setActionError('')
    try {
      if (target.action === 'delete') await deleteProduct(target.product.id)
      else await setProductActive(target.product.id, !target.product.active)
      setTarget(null)
      table.refresh()
    } catch (error) {
      setActionError(getErrorMessage(error, 'Unable to update product.'))
    } finally {
      setSaving(false)
    }
  }

  const columns: AdminColumn<AdminProduct>[] = [
    { key: 'name', header: 'Product', render: (product) => product.name },
    { key: 'seller', header: 'Seller ID', render: (product) => product.sellerId ?? '—' },
    { key: 'price', header: 'Price', render: (product) => money.format(product.price) },
    { key: 'stock', header: 'Stock', render: (product) => product.stockQuantity },
    { key: 'status', header: 'Status', render: (product) => <StatusBadge active={product.active} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (product) => (
        <div className="admin-row-actions">
          <Button className="button-outline button-small" type="button" onClick={() => setTarget({ product, action: 'toggle' })}>
            {product.active ? 'Disable' : 'Enable'}
          </Button>
          <Button className="button-danger button-small" type="button" onClick={() => setTarget({ product, action: 'delete' })}>
            Delete
          </Button>
        </div>
      ),
    },
  ]

  const deleting = target?.action === 'delete'
  return (
    <div className="admin-page">
      <PageHeading eyebrow="CATALOG CONTROL" title="Products" description="Monitor catalog listings and remove inappropriate or obsolete listings." />
      {actionError && <p className="admin-action-error" role="alert">{actionError}</p>}
      <AdminDataTable data={table.data} columns={columns} loading={table.loading} error={table.error} onRetry={table.refresh} onPageChange={setPage} />
      {target && (
        <ConfirmDialog
          title={deleting ? 'Delete product permanently?' : `${target.product.active ? 'Disable' : 'Enable'} product?`}
          message={deleting
            ? `"${target.product.name}" will be deleted from the catalog. This action cannot be undone.`
            : `"${target.product.name}" will ${target.product.active ? 'no longer appear in the customer catalog' : 'be available in the customer catalog'}.`}
          confirmLabel={deleting ? 'Delete product' : target.product.active ? 'Disable product' : 'Enable product'}
          busy={saving}
          onCancel={() => setTarget(null)}
          onConfirm={applyAction}
        />
      )}
    </div>
  )
}
