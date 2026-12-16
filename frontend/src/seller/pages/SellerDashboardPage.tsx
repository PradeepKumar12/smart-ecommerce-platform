import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import {
  getLowStock,
  getSellerEarnings,
  getSellerProfile,
  getSellerProducts,
  getSellerSales,
  type SellerEarnings,
  type SellerProduct,
  type SellerProfile,
  type SellerSales,
} from '../api/sellerApi'
import LowStockList from '../components/LowStockList'
import SummaryCard from '../components/SummaryCard'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function SellerDashboardPage() {
  const [profile, setProfile] = useState<SellerProfile | null>(null)
  const [products, setProducts] = useState<SellerProduct[]>([])
  const [sales, setSales] = useState<SellerSales | null>(null)
  const [earnings, setEarnings] = useState<SellerEarnings | null>(null)
  const [lowStock, setLowStock] = useState<SellerProduct[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  async function load() {
    setLoading(true)
    setError('')
    try {
      const [profileData, productsData, salesData, earningsData, lowStockData] = await Promise.all([
        getSellerProfile(),
        getSellerProducts(),
        getSellerSales(),
        getSellerEarnings(),
        getLowStock(10),
      ])
      setProfile(profileData)
      setProducts(productsData)
      setSales(salesData)
      setEarnings(earningsData)
      setLowStock(lowStockData)
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load seller dashboard.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let active = true
    Promise.all([
      getSellerProfile(),
      getSellerProducts(),
      getSellerSales(),
      getSellerEarnings(),
      getLowStock(10),
    ]).then(([profileData, productsData, salesData, earningsData, lowStockData]) => {
      if (!active) return
      setProfile(profileData)
      setProducts(productsData)
      setSales(salesData)
      setEarnings(earningsData)
      setLowStock(lowStockData)
      setLoading(false)
    }).catch((requestError) => {
      if (!active) return
      setError(getErrorMessage(requestError, 'Unable to load seller dashboard.'))
      setLoading(false)
    })
    return () => { active = false }
  }, [])

  if (loading) return <Loader>Loading seller overview…</Loader>
  return (
    <div className="seller-page">
      <ErrorMessage message={error} />
      {error && <button type="button" className="button button-outline" onClick={() => void load()}>Try again</button>}
      {profile && (
        <>
          <div className="seller-page-heading">
            <div><p className="eyebrow">SELLER OVERVIEW</p><h1>{profile.storeName}</h1></div>
            <span className={`seller-status seller-status-${profile.status.toLowerCase()}`}>{profile.status}</span>
          </div>
          <div className="seller-summary-grid">
            <SummaryCard label="Available stock" value={String(products.reduce((total, product) => total + product.stockQuantity, 0))} />
            <SummaryCard label="Sold quantity" value={String(sales?.soldQuantity ?? 0)} />
            <SummaryCard label="Total orders" value={String(sales?.totalOrders ?? 0)} />
            <SummaryCard label="Net revenue" value={money.format(earnings?.netRevenue ?? 0)} />
          </div>
          <div className="seller-dashboard-grid">
            <section className="seller-panel">
              <h2>Low stock alerts</h2>
              <LowStockList products={lowStock} />
            </section>
            <section className="seller-panel">
              <h2>Earnings summary</h2>
              <dl className="seller-definition-list">
                <div><dt>Gross sales</dt><dd>{money.format(earnings?.grossSales ?? 0)}</dd></div>
                <div><dt>Refunds</dt><dd>{money.format(earnings?.refunds ?? 0)}</dd></div>
                <div><dt>Net revenue</dt><dd>{money.format(earnings?.netRevenue ?? 0)}</dd></div>
              </dl>
            </section>
          </div>
        </>
      )}
    </div>
  )
}
