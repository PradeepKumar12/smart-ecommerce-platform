import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { checkout } from '../../shared/api/orders'
import { getCart, removeCartItem, updateCartItem } from '../../shared/api/cart'
import { getErrorMessage } from '../../shared/api/client'
import { formatMoney } from '../../shared/format'
import type { CartResponse } from '../../shared/types'

export default function CartPage() {
  const navigate = useNavigate()
  const [cart, setCart] = useState<CartResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getCart()
      .then((response) => {
        if (active) setCart(response)
      })
      .catch((requestError: unknown) => {
        if (active) setError(getErrorMessage(requestError, 'Your bag could not be loaded.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  async function changeQuantity(productId: number, quantity: number) {
    setBusy(true)
    setError('')
    try {
      setCart(await updateCartItem(productId, quantity))
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'The quantity could not be updated.'))
    } finally {
      setBusy(false)
    }
  }

  async function removeItem(productId: number) {
    setBusy(true)
    setError('')
    try {
      setCart(await removeCartItem(productId))
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'This item could not be removed.'))
    } finally {
      setBusy(false)
    }
  }

  async function placeOrder() {
    setBusy(true)
    setError('')
    try {
      const order = await checkout()
      navigate(`/checkout/${order.id}`)
    } catch (requestError) {
      setError(`${getErrorMessage(requestError, 'Checkout could not be completed.')} Check your order history before trying again.`)
    } finally {
      setBusy(false)
    }
  }

  if (loading) return <div className="page-container loading-state" role="status">Opening your bag…</div>

  return (
    <section className="page-container content-page">
      <div className="section-heading page-title-row">
        <div>
          <p className="eyebrow">YOUR PICKS</p>
          <h1>Your bag<span className="title-period">.</span></h1>
        </div>
        <Link className="text-link" to="/products">← Keep browsing</Link>
      </div>

      {error && <div className="notice error-notice" role="alert">{error}</div>}

      {!cart && error ? null : !cart?.items.length ? (
        <div className="empty-state empty-panel">
          <span className="empty-spark" aria-hidden="true">✳</span>
          <h2>Your bag is taking a breather.</h2>
          <p>Find something lovely and it’ll be waiting here.</p>
          <Link className="button button-primary" to="/products">Explore products</Link>
        </div>
      ) : (
        <div className="cart-layout">
          <div className="cart-items">
            {cart.items.map((item, index) => (
              <article className="cart-item" key={item.itemId}>
                <div className={`cart-item-art product-art-${index % 4}`} aria-hidden="true">
                  <span>{item.productName.slice(0, 1).toUpperCase()}</span>
                </div>
                <div className="cart-item-info">
                  <h2>{item.productName}</h2>
                  <p>{formatMoney(item.price)} each</p>
                  <button className="text-button remove-button" type="button" onClick={() => void removeItem(item.productId)} disabled={busy}>
                    Remove
                  </button>
                </div>
                <div className="quantity-control" aria-label={`Quantity for ${item.productName}`}>
                  <button
                    type="button"
                    aria-label={`Decrease ${item.productName} quantity`}
                    onClick={() => void changeQuantity(item.productId, item.quantity - 1)}
                    disabled={busy || item.quantity <= 1}
                  >
                    −
                  </button>
                  <span>{item.quantity}</span>
                  <button
                    type="button"
                    aria-label={`Increase ${item.productName} quantity`}
                    onClick={() => void changeQuantity(item.productId, item.quantity + 1)}
                    disabled={busy}
                  >
                    +
                  </button>
                </div>
                <strong className="cart-item-subtotal">{formatMoney(item.subtotal)}</strong>
              </article>
            ))}
          </div>

          <aside className="summary-card">
            <p className="eyebrow">THE TOTAL</p>
            <h2>Order summary</h2>
            <div className="summary-row">
              <span>Subtotal</span>
              <strong>{formatMoney(cart.total)}</strong>
            </div>
            <div className="summary-row">
              <span>Shipping</span>
              <span className="muted">Calculated at checkout</span>
            </div>
            <div className="summary-total">
              <span>Total</span>
              <strong>{formatMoney(cart.total)}</strong>
            </div>
            <button className="button button-primary button-wide" type="button" onClick={() => void placeOrder()} disabled={busy}>
              {busy ? 'Working…' : 'Place order & pay'}
            </button>
            <p className="summary-note">Your order will be created securely with your account.</p>
          </aside>
        </div>
      )}
    </section>
  )
}
