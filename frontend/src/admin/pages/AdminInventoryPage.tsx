import { useCallback, useState, type FormEvent } from 'react'
import { getLowStock, type AdminProduct } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import usePagedAdminData from '../hooks/usePagedAdminData'
import { PageHeading } from './AdminCustomersPage'

const PAGE_SIZE = 20

export default function AdminInventoryPage() {
  const [page, setPage] = useState(0)
  const [thresholdInput, setThresholdInput] = useState('10')
  const [threshold, setThreshold] = useState(10)
  const loadPage = useCallback(
    () => getLowStock({ page, size: PAGE_SIZE, threshold }),
    [page, threshold],
  )
  const table = usePagedAdminData(loadPage)

  function applyThreshold(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const parsed = Number(thresholdInput)
    if (!Number.isInteger(parsed) || parsed < 0) return
    setPage(0)
    setThreshold(parsed)
  }

  const columns: AdminColumn<AdminProduct>[] = [
    { key: 'name', header: 'Product', render: (product) => product.name },
    { key: 'seller', header: 'Seller ID', render: (product) => product.sellerId ?? '—' },
    { key: 'stock', header: 'Available stock', render: (product) => <strong className="admin-low-stock">{product.stockQuantity}</strong> },
    { key: 'status', header: 'Catalog status', render: (product) => product.active ? 'Active' : 'Disabled' },
  ]

  return (
    <div className="admin-page">
      <PageHeading eyebrow="STOCK MONITORING" title="Inventory" description="Review products at or below the selected stock threshold." />
      <form className="admin-filters" onSubmit={applyThreshold}>
        <label>
          Low-stock threshold
          <input type="number" min="0" step="1" value={thresholdInput} onChange={(event) => setThresholdInput(event.target.value)} />
        </label>
        <button className="button button-primary button-small" type="submit">Apply</button>
      </form>
      <AdminDataTable data={table.data} columns={columns} loading={table.loading} error={table.error} onRetry={table.refresh} onPageChange={setPage} />
    </div>
  )
}
