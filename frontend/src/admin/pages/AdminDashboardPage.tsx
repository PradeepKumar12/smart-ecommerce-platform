import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import {
  getCustomers,
  getOrders,
  getPayments,
  getPlatformSales,
  getProducts,
  getSellers,
  type AdminSales,
} from '../api/adminApi'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function AdminDashboardPage() {
  const [counts, setCounts] = useState({ customers: 0, sellers: 0, products: 0, orders: 0, payments: 0 })
  const [sales, setSales] = useState<AdminSales | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([
      getCustomers({ page: 0, size: 1 }),
      getSellers({ page: 0, size: 1 }),
      getProducts({ page: 0, size: 1 }),
      getOrders({ page: 0, size: 1 }),
      getPayments({ page: 0, size: 1 }),
      getPlatformSales(),
    ]).then(([customers, sellers, products, orders, payments, salesReport]) => {
      if (!active) return
      setCounts({
        customers: customers.totalElements,
        sellers: sellers.totalElements,
        products: products.totalElements,
        orders: orders.totalElements,
        payments: payments.totalElements,
      })
      setSales(salesReport)
      setError('')
      setLoading(false)
    }).catch((requestError: unknown) => {
      if (!active) return
      setError(getErrorMessage(requestError, 'Unable to load platform overview.'))
      setLoading(false)
    })
    return () => { active = false }
  }, [reloadKey])

  function retryOverview() {
    setError('')
    setLoading(true)
    setReloadKey((key) => key + 1)
  }

  if (loading) return <Loader>Loading administration overview…</Loader>
  return (
    <div className="admin-page">
      <div className="admin-page-heading">
        <div><p className="eyebrow">PLATFORM CONTROL</p><h1>Administration overview</h1></div>
      </div>
      <ErrorMessage message={error} />
      {error && <Button className="button-outline" type="button" onClick={retryOverview}>Try again</Button>}
      {!error && (
        <>
          <div className="admin-card-grid">
            <OverviewCard label="Customers" value={String(counts.customers)} to="/admin/customers" />
            <OverviewCard label="Sellers" value={String(counts.sellers)} to="/admin/sellers" />
            <OverviewCard label="Products" value={String(counts.products)} to="/admin/products" />
            <OverviewCard label="Orders" value={String(counts.orders)} to="/admin/orders" />
            <OverviewCard label="Payments" value={String(counts.payments)} to="/admin/payments" />
          </div>
          <section className="admin-panel admin-revenue-overview">
            <div>
              <p className="admin-metric-label">Net platform revenue</p>
              <strong>{money.format(sales?.netRevenue ?? 0)}</strong>
            </div>
            <div className="admin-revenue-detail">
              <span>Gross {money.format(sales?.grossSales ?? 0)}</span>
              <span>Refunds {money.format(sales?.refunds ?? 0)}</span>
              <Link to="/admin/reports">View revenue reports</Link>
            </div>
          </section>
        </>
      )}
    </div>
  )
}

function OverviewCard({ label, value, to }: { label: string; value: string; to: string }) {
  return (
    <Link to={to} className="admin-overview-card">
      <span>{label}</span>
      <strong>{value}</strong>
      <small>Manage {label.toLowerCase()}</small>
    </Link>
  )
}
