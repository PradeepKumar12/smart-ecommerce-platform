import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../../shared/api/client'
import { cancelOrder, getOrder } from '../../shared/api/orders'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import { formatMoney } from '../../shared/format'
import { parseId } from '../../shared/ids'
import type { Order } from '../../shared/types'

export default function OrderDetailsPage() {
  const { id: idParam } = useParams()
  const id = parseId(idParam)
  const [order, setOrder] = useState<Order | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (id === null) return
    let active = true
    getOrder(id)
      .then((result) => { if (active) setOrder(result) })
      .catch((failure: unknown) => { if (active) setError(getErrorMessage(failure, 'Order could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])

  async function cancel() {
    if (!order) return
    setBusy(true)
    setError('')
    try {
      setOrder(await cancelOrder(order.id))
      setConfirming(false)
    } catch (failure) {
      setError(getErrorMessage(failure, 'The order could not be cancelled.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="page-container content-page">
      <Link className="text-link" to="/orders">← Back to your orders</Link>
      {id === null ? <ErrorMessage message="Invalid order ID." /> : loading ? (
        <Loader>Loading order…</Loader>
      ) : (
        <>
          <ErrorMessage message={error} />
          {order && (
            <article className="order-card detail-card">
              <p className="eyebrow">ORDER #{order.id}</p>
              <h1>Order details</h1>
              <p>Status: <strong>{order.status}</strong></p>
              <div className="order-lines">
                {order.items.map((item) => (
                  <div className="order-line" key={item.id}>
                    <span>{item.quantity} × {item.productName}</span>
                    <span>{formatMoney(item.subtotal)}</span>
                  </div>
                ))}
              </div>
              <div className="order-card-total"><span>Total</span><strong>{formatMoney(order.totalAmount)}</strong></div>
              {order.status === 'PENDING' && <Link className="button button-primary" to={`/checkout/${order.id}`}>Payment options</Link>}
              {(order.status === 'PENDING' || order.status === 'CONFIRMED') && (
                confirming ? (
                  <div className="confirmation-panel">
                    <p>Cancelling restores stock but does not automatically refund a payment.</p>
                    <Button className="button-dark" type="button" disabled={busy} onClick={() => void cancel()}>
                      {busy ? 'Cancelling…' : 'Confirm cancellation'}
                    </Button>
                    <Button className="button-outline" type="button" disabled={busy} onClick={() => setConfirming(false)}>
                      Keep order
                    </Button>
                  </div>
                ) : (
                  <Button className="button-outline" type="button" onClick={() => setConfirming(true)}>Cancel order</Button>
                )
              )}
            </article>
          )}
        </>
      )}
    </section>
  )
}
