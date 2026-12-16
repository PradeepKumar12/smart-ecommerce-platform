import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import { getPlatformSales, type AdminSales } from '../api/adminApi'
import { PageHeading } from './AdminCustomersPage'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

interface ReportRequestState {
  reloadKey: number
  report: AdminSales | null
  error: string
}

export default function AdminReportsPage() {
  const [requestState, setRequestState] = useState<ReportRequestState | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    getPlatformSales().then((result) => {
      if (active) setRequestState({ reloadKey, report: result, error: '' })
    }).catch((requestError: unknown) => {
      if (active) {
        setRequestState({
          reloadKey,
          report: null,
          error: getErrorMessage(requestError, 'Unable to load platform sales report.'),
        })
      }
    })
    return () => { active = false }
  }, [reloadKey])

  const isCurrent = requestState?.reloadKey === reloadKey
  const loading = !isCurrent
  const error = isCurrent ? requestState.error : ''
  const report = isCurrent ? requestState.report : null

  return (
    <div className="admin-page">
      <PageHeading eyebrow="FINANCIAL REPORTING" title="Platform revenue" description="Figures are supplied by persisted order and payment records." />
      {loading && <Loader>Loading sales report…</Loader>}
      {!loading && error && (
        <div className="admin-table-state">
          <ErrorMessage message={error} />
          <Button className="button-outline" type="button" onClick={() => setReloadKey((key) => key + 1)}>Try again</Button>
        </div>
      )}
      {!loading && !error && report && (
        <>
          <section className="admin-metric-grid">
            <Metric label="Gross sales" value={money.format(report.grossSales)} />
            <Metric label="Refunds" value={money.format(report.refunds)} />
            <Metric label="Net revenue" value={money.format(report.netRevenue)} />
          </section>
          <div className="admin-report-grid">
            <AmountTable title="Daily sales" rows={report.dailySales} emptyText="No daily sales recorded." />
            <AmountTable title="Monthly sales" rows={report.monthlySales} emptyText="No monthly sales recorded." />
            <AmountTable
              title="Seller net revenue"
              rows={report.sellerNetRevenue}
              keyLabel="Seller ID"
              emptyText="No seller revenue recorded."
            />
          </div>
        </>
      )}
    </div>
  )
}

function Metric({ label, value }: { label: string; value: string }) {
  return <article className="admin-metric"><span>{label}</span><strong>{value}</strong></article>
}

function AmountTable({
  title,
  rows,
  keyLabel = 'Period',
  emptyText,
}: {
  title: string
  rows: Record<string, number>
  keyLabel?: string
  emptyText: string
}) {
  const entries = Object.entries(rows)
  return (
    <section className="admin-panel">
      <h2>{title}</h2>
      {entries.length === 0 ? <p className="admin-empty">{emptyText}</p> : (
        <div className="admin-table-wrap">
          <table className="admin-table">
            <thead><tr><th>{keyLabel}</th><th>Revenue</th></tr></thead>
            <tbody>{entries.map(([key, amount]) => (
              <tr key={key}><td>{key}</td><td>{money.format(amount)}</td></tr>
            ))}</tbody>
          </table>
        </div>
      )}
    </section>
  )
}
