import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import { getSellerOrders, type SellerOrder } from '../api/sellerApi'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function SellerOrdersPage() {
  const [orders, setOrders] = useState<SellerOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getSellerOrders()
      .then((orderData) => {
        if (active) setOrders(orderData)
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Unable to load seller orders.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  if (loading) return <Loader>Loading seller orders…</Loader>
  return (
    <div className="seller-page">
      <div className="seller-page-heading">
        <div><p className="eyebrow">FULFILLMENT</p><h1>Orders</h1></div>
      </div>
      <ErrorMessage message={error} />
      {orders.length === 0 ? (
        <p className="seller-empty">No orders contain your items.</p>
      ) : (
        <div className="seller-order-list">
          {orders.map((order) => (
            <article className="seller-order-card" key={order.id}>
              <header>
                <strong>Order #{order.id}</strong>
                <span className="seller-status">{order.status}</span>
                <strong>{money.format(order.sellerSubtotal)}</strong>
              </header>
              <ul>
                {order.items.map((item) => (
                  <li key={item.id}>
                    <span>{item.productName}</span>
                    <span>Qty {item.quantity}</span>
                    <strong>{money.format(item.subtotal)}</strong>
                  </li>
                ))}
              </ul>
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
