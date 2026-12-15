import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { getOrders } from '../../shared/api/orders'
import { getErrorMessage } from '../../shared/api/client'
import { formatMoney } from '../../shared/format'
import type { Order } from '../../shared/types'

interface OrdersLocationState {
  createdOrderId?: number
}

export default function OrdersPage() {
  const location = useLocation()
  const state = location.state as OrdersLocationState | null
  const [orders, setOrders] = useState<Order[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getOrders()
      .then((result) => {
        if (active) setOrders(result)
      })
      .catch((requestError: unknown) => {
        if (active) setError(getErrorMessage(requestError, 'Your order history could not be loaded.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  return (
    <section className="page-container content-page">
      <div className="section-heading page-title-row">
        <div>
          <p className="eyebrow">THE STORY SO FAR</p>
          <h1>Your orders<span className="title-period">.</span></h1>
        </div>
        <Link className="text-link" to="/products">← Back to the collection</Link>
      </div>

      {state?.createdOrderId && (
        <div className="notice success-notice" role="status">
          Order #{state.createdOrderId} is in. Thanks for choosing us.
        </div>
      )}
      {error && <div className="notice error-notice" role="alert">{error}</div>}
      {loading ? (
        <div className="loading-state" role="status">Gathering your order history…</div>
      ) : orders.length ? (
        <div className="order-list">
          {orders.map((order) => (
            <article className="order-card" key={order.id}>
              <div className="order-card-top">
                <div>
                  <p className="eyebrow">ORDER #{order.id}</p>
                  <h2>{new Date(order.createdAt).toLocaleDateString(undefined, {
                    year: 'numeric',
                    month: 'long',
                    day: 'numeric',
                  })}</h2>
                </div>
                <span className={`status-pill status-${order.status.toLowerCase()}`}>{order.status}</span>
              </div>
              <div className="order-lines">
                {order.items.map((item) => (
                  <div className="order-line" key={item.id}>
                    <span>{item.quantity} × {item.productName}</span>
                    <span>{formatMoney(item.subtotal)}</span>
                  </div>
                ))}
              </div>
              <div className="order-card-total">
                <span>Total</span>
                <strong>{formatMoney(order.totalAmount)}</strong>
              </div>
              <Link className="text-link" to={`/orders/${order.id}`}>View order details</Link>
            </article>
          ))}
        </div>
      ) : !error ? (
        <div className="empty-state empty-panel">
          <span className="empty-spark" aria-hidden="true">✳</span>
          <h2>Nothing on the books yet.</h2>
          <p>Your next favorite is one good find away.</p>
          <Link className="button button-primary" to="/products">Explore products</Link>
        </div>
      ) : null}
    </section>
  )
}
