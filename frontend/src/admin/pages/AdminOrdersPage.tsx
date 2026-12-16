import { useCallback, useState, type FormEvent } from 'react'
import { getOrders, type AdminDateFilter, type AdminOrder, type AdminOrderStatus } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import usePagedAdminData from '../hooks/usePagedAdminData'
import { PageHeading } from './AdminCustomersPage'

const PAGE_SIZE = 20
const ORDER_STATUSES: AdminOrderStatus[] = ['PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED']
const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function AdminOrdersPage() {
  const [page, setPage] = useState(0)
  const [filters, setFilters] = useState<{ status: string; from: string; to: string }>({ status: '', from: '', to: '' })
  const [draft, setDraft] = useState(filters)
  const loadPage = useCallback(() => {
    const params: AdminDateFilter = { page, size: PAGE_SIZE }
    if (filters.status) params.status = filters.status
    if (filters.from) params.from = filters.from
    if (filters.to) params.to = filters.to
    return getOrders(params)
  }, [page, filters])
  const table = usePagedAdminData(loadPage)

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setFilters(draft)
  }

  const columns: AdminColumn<AdminOrder>[] = [
    { key: 'order', header: 'Order', render: (order) => `#${order.id}` },
    { key: 'customer', header: 'Customer ID', render: (order) => order.userId },
    { key: 'items', header: 'Items', render: (order) => order.items.reduce((count, item) => count + item.quantity, 0) },
    { key: 'total', header: 'Total', render: (order) => money.format(order.totalAmount) },
    { key: 'status', header: 'Status', render: (order) => <span className="admin-status is-neutral">{order.status}</span> },
    { key: 'date', header: 'Placed', render: (order) => new Date(order.createdAt).toLocaleString() },
  ]

  return (
    <div className="admin-page">
      <PageHeading eyebrow="ORDER MONITORING" title="Orders" description="Review orders with server-side status and date filters." />
      <form className="admin-filters" onSubmit={applyFilters}>
        <label>Status
          <select value={draft.status} onChange={(event) => setDraft({ ...draft, status: event.target.value })}>
            <option value="">All statuses</option>
            {ORDER_STATUSES.map((status) => <option key={status} value={status}>{status}</option>)}
          </select>
        </label>
        <label>From<input type="date" value={draft.from} onChange={(event) => setDraft({ ...draft, from: event.target.value })} /></label>
        <label>To<input type="date" value={draft.to} onChange={(event) => setDraft({ ...draft, to: event.target.value })} /></label>
        <button className="button button-primary button-small" type="submit">Filter</button>
      </form>
      <AdminDataTable data={table.data} columns={columns} loading={table.loading} error={table.error} onRetry={table.refresh} onPageChange={setPage} />
    </div>
  )
}
