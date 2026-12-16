import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import {
  getSellerEarnings,
  getSellerSales,
  type SellerEarnings,
  type SellerSales,
} from '../api/sellerApi'
import SummaryCard from '../components/SummaryCard'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function SellerReportsPage() {
  const [sales, setSales] = useState<SellerSales | null>(null)
  const [earnings, setEarnings] = useState<SellerEarnings | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([getSellerSales(), getSellerEarnings()])
      .then(([salesData, earningsData]) => {
        if (!active) return
        setSales(salesData)
        setEarnings(earningsData)
        setLoading(false)
      })
      .catch((requestError) => {
        if (!active) return
        setError(getErrorMessage(requestError, 'Unable to load sales reports.'))
        setLoading(false)
      })
    return () => { active = false }
  }, [])

  if (loading) return <Loader>Loading sales reports…</Loader>
  return (
    <div className="seller-page">
      <div className="seller-page-heading">
        <div><p className="eyebrow">FINANCIALS</p><h1>Sales and earnings</h1></div>
      </div>
      <ErrorMessage message={error} />
      <div className="seller-summary-grid">
        <SummaryCard label="Gross sales" value={money.format(earnings?.grossSales ?? 0)} />
        <SummaryCard label="Refunds" value={money.format(earnings?.refunds ?? 0)} />
        <SummaryCard label="Net revenue" value={money.format(earnings?.netRevenue ?? 0)} />
        <SummaryCard label="Sold quantity" value={String(sales?.soldQuantity ?? 0)} />
      </div>
      <div className="seller-dashboard-grid">
        <section className="seller-panel">
          <h2>Daily sales</h2>
          <SalesRows rows={sales?.dailySales ?? {}} />
        </section>
        <section className="seller-panel">
          <h2>Monthly sales</h2>
          <SalesRows rows={sales?.monthlySales ?? {}} />
        </section>
      </div>
    </div>
  )
}

function SalesRows({ rows }: { rows: Record<string, number> }) {
  const entries = Object.entries(rows)
  if (entries.length === 0) return <p className="seller-empty">No sales in this period.</p>
  return (
    <dl className="seller-definition-list">
      {entries.map(([period, amount]) => (
        <div key={period}><dt>{period}</dt><dd>{money.format(amount)}</dd></div>
      ))}
    </dl>
  )
}
