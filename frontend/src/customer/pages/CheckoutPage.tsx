import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getErrorMessage } from '../../shared/api/client'
import { getOrder } from '../../shared/api/orders'
import { getPayment, initiatePayment, retryPayment } from '../../shared/api/payments'
import { useAuth } from '../../shared/auth/useAuth'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import { formatMoney } from '../../shared/format'
import { parseId } from '../../shared/ids'
import type { Order, Payment, SimulationMode } from '../../shared/types'
import { clearPaymentAttempt, readPaymentAttempt, savePaymentAttempt, type PaymentAttempt } from '../paymentAttempt'

export default function CheckoutPage() {
  const { id: idParam } = useParams()
  const id = parseId(idParam)
  const { session } = useAuth()
  const email = session?.email
  const [order, setOrder] = useState<Order | null>(null)
  const [payment, setPayment] = useState<Payment | null>(null)
  const [attempt, setAttempt] = useState<PaymentAttempt | null>(null)
  const [mode, setMode] = useState<SimulationMode>('SUCCESS')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const processing = useRef(false)

  useEffect(() => {
    if (id === null || !email) return
    const orderId = id
    const userEmail = email
    let active = true
    async function load() {
      try {
        const foundOrder = await getOrder(orderId)
        const foundPayment = await getPayment(orderId)
        let saved = readPaymentAttempt(userEmail, orderId)
        if (saved && foundPayment?.idempotencyKey === saved.key) {
          if (foundPayment.operation !== saved.operation) {
            throw new Error('Saved payment attempt does not match the recorded operation. Contact support.')
          }
          clearPaymentAttempt(userEmail, orderId)
          saved = null
        }
        if (active) {
          setOrder(foundOrder)
          setPayment(foundPayment)
          setAttempt(saved)
        }
      } catch (failure) {
        if (active) setError(getErrorMessage(failure, 'Checkout could not be loaded.'))
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [id, email])

  async function pay() {
    if (!order || !email || processing.current) return
    processing.current = true
    setBusy(true)
    setError('')
    try {
      const current = attempt ?? {
        orderId: order.id,
        key: crypto.randomUUID(),
        mode,
        operation: payment?.status === 'FAILED' ? 'RETRY' as const : 'INITIATE' as const,
      }
      if (!attempt) {
        savePaymentAttempt(email, current)
        setAttempt(current)
      }
      const result = current.operation === 'INITIATE'
        ? await initiatePayment(current.orderId, current.mode, current.key)
        : await retryPayment(current.orderId, current.mode, current.key)
      setPayment(result)
      clearPaymentAttempt(email, order.id)
      setAttempt(null)
      if (result.status === 'SUCCESS') {
        try {
          setOrder(await getOrder(order.id))
        } catch (failure) {
          setError(`Payment was recorded, but the order could not be refreshed. ${getErrorMessage(failure, 'Please check your orders.')}`)
        }
      }
    } catch (failure) {
      setError(`${getErrorMessage(failure, 'Payment could not be confirmed.')} Retry the same request or check your order history.`)
    } finally {
      processing.current = false
      setBusy(false)
    }
  }

  const canPay = !!order && (attempt !== null
    || (order.status === 'PENDING' && (payment === null || payment.status === 'FAILED')))

  return (
    <section className="page-container content-page">
      <Link className="text-link" to={id === null ? '/orders' : `/orders/${id}`}>← Back to order</Link>
      {id === null ? <ErrorMessage message="Invalid order ID." /> : loading ? (
        <Loader>Loading checkout…</Loader>
      ) : (
        <>
          <ErrorMessage message={error} />
          {order && (
            <div className="detail-card">
              <p className="eyebrow">SIMULATED PAYMENT</p>
              <h1>Checkout for order #{order.id}</h1>
              <p>Total: <strong>{formatMoney(order.totalAmount)}</strong></p>
              <p>Order status: <strong>{order.status}</strong></p>
              {payment && <p>Payment status: <strong>{payment.status}</strong></p>}
              {payment?.failureReason && <p>{payment.failureReason}</p>}
              <p>No real payment is taken.</p>
              {attempt && <p role="status">A previous request is unconfirmed. Retrying will use its original key and outcome.</p>}
              {canPay && (
                <>
                  <label className="payment-choice">
                    Simulated outcome
                    <select value={attempt?.mode ?? mode} disabled={busy || attempt !== null}
                      onChange={(event) => {
                        const value = event.target.value
                        if (value === 'SUCCESS' || value === 'FAILED') setMode(value)
                        else setError('Invalid simulated payment outcome.')
                      }}>
                      <option value="SUCCESS">Success</option>
                      <option value="FAILED">Failure</option>
                    </select>
                  </label>
                  <Button className="button-primary" type="button" disabled={busy} onClick={() => void pay()}>
                    {busy ? 'Processing…' : attempt ? 'Retry same request' : payment?.status === 'FAILED' ? 'Retry payment' : 'Simulate payment'}
                  </Button>
                </>
              )}
              <p><Link className="text-link" to={`/orders/${order.id}`}>View order details</Link></p>
            </div>
          )}
        </>
      )}
    </section>
  )
}
