import { useCallback, useState, type FormEvent } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import { getPayments, refundPayment, type AdminDateFilter, type AdminPayment, type AdminPaymentOperation, type AdminPaymentStatus } from '../api/adminApi'
import AdminDataTable, { type AdminColumn } from '../components/AdminDataTable'
import ConfirmDialog from '../components/ConfirmDialog'
import usePagedAdminData from '../hooks/usePagedAdminData'
import { PageHeading } from './AdminCustomersPage'

const PAGE_SIZE = 20
const PAYMENT_STATUSES: AdminPaymentStatus[] = ['PENDING', 'SUCCESS', 'FAILED', 'REFUNDED']
const PAYMENT_OPERATIONS: AdminPaymentOperation[] = ['INITIATE', 'RETRY', 'REFUND']
const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function AdminPaymentsPage() {
  const [page, setPage] = useState(0)
  const [filters, setFilters] = useState<{ status: string; operation: string; from: string; to: string }>({
    status: '', operation: '', from: '', to: '',
  })
  const [draft, setDraft] = useState(filters)
  const [target, setTarget] = useState<AdminPayment | null>(null)
  const [idempotencyKey, setIdempotencyKey] = useState('')
  const [saving, setSaving] = useState(false)
  const [actionError, setActionError] = useState('')
  const loadPage = useCallback(() => {
    const params: AdminDateFilter = { page, size: PAGE_SIZE }
    if (filters.status) params.status = filters.status
    if (filters.operation) params.operation = filters.operation
    if (filters.from) params.from = filters.from
    if (filters.to) params.to = filters.to
    return getPayments(params)
  }, [page, filters])
  const table = usePagedAdminData(loadPage)

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setPage(0)
    setFilters(draft)
  }

  async function submitRefund() {
    if (!target || !idempotencyKey) return
    setSaving(true)
    setActionError('')
    try {
      await refundPayment(target.orderId, idempotencyKey)
      setTarget(null)
      table.refresh()
    } catch (error) {
      setActionError(getErrorMessage(error, 'Unable to refund this payment.'))
    } finally {
      setSaving(false)
    }
  }

  const columns: AdminColumn<AdminPayment>[] = [
    { key: 'payment', header: 'Payment', render: (payment) => `#${payment.id}` },
    { key: 'order', header: 'Order', render: (payment) => `#${payment.orderId}` },
    { key: 'amount', header: 'Amount', render: (payment) => money.format(payment.amount) },
    { key: 'operation', header: 'Operation', render: (payment) => payment.operation },
    { key: 'status', header: 'Status', render: (payment) => <span className="admin-status is-neutral">{payment.status}</span> },
    { key: 'date', header: 'Updated', render: (payment) => new Date(payment.updatedAt).toLocaleString() },
    {
      key: 'action',
      header: 'Action',
      render: (payment) => payment.status === 'SUCCESS' && payment.operation !== 'REFUND'
        ? (
          <Button
            className="button-outline button-small"
            type="button"
            onClick={() => {
              setActionError('')
              setIdempotencyKey(crypto.randomUUID())
              setTarget(payment)
            }}
          >
            Refund
          </Button>
        )
        : '—',
    },
  ]

  return (
    <div className="admin-page">
      <PageHeading eyebrow="PAYMENT OPERATIONS" title="Payments" description="Monitor simulated payments and issue eligible refunds." />
      {actionError && <p className="admin-action-error" role="alert">{actionError}</p>}
      <form className="admin-filters" onSubmit={applyFilters}>
        <label>Status
          <select value={draft.status} onChange={(event) => setDraft({ ...draft, status: event.target.value })}>
            <option value="">All statuses</option>
            {PAYMENT_STATUSES.map((status) => <option key={status} value={status}>{status}</option>)}
          </select>
        </label>
        <label>Operation
          <select value={draft.operation} onChange={(event) => setDraft({ ...draft, operation: event.target.value })}>
            <option value="">All operations</option>
            {PAYMENT_OPERATIONS.map((operation) => <option key={operation} value={operation}>{operation}</option>)}
          </select>
        </label>
        <label>From<input type="date" value={draft.from} onChange={(event) => setDraft({ ...draft, from: event.target.value })} /></label>
        <label>To<input type="date" value={draft.to} onChange={(event) => setDraft({ ...draft, to: event.target.value })} /></label>
        <button className="button button-primary button-small" type="submit">Filter</button>
      </form>
      <AdminDataTable data={table.data} columns={columns} loading={table.loading} error={table.error} onRetry={table.refresh} onPageChange={setPage} />
      {target && (
        <ConfirmDialog
          title={`Refund order #${target.orderId}?`}
          message={`Issue a simulated refund of ${money.format(target.amount)}? This operation will be recorded against the order.`}
          confirmLabel="Issue refund"
          busy={saving}
          onCancel={() => setTarget(null)}
          onConfirm={submitRefund}
        />
      )}
    </div>
  )
}
