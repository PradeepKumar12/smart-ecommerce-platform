import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { getOrder } from '../../shared/api/orders'
import { getPayment, initiatePayment, retryPayment } from '../../shared/api/payments'
import type { Order, Payment } from '../../shared/types'
import CheckoutPage from './CheckoutPage'

vi.mock('../../shared/auth/useAuth', () => ({
  useAuth: () => ({ session: { email: 'buyer@example.com' } }),
}))
vi.mock('../../shared/api/orders', () => ({ getOrder: vi.fn() }))
vi.mock('../../shared/api/payments', () => ({
  getPayment: vi.fn(), initiatePayment: vi.fn(), retryPayment: vi.fn(),
}))

const firstKey = '11111111-1111-4111-8111-111111111111'
const secondKey = '22222222-2222-4222-8222-222222222222'
const pendingOrder: Order = {
  id: 12, userId: 7, status: 'PENDING', totalAmount: 25,
  createdAt: '', updatedAt: '', items: [],
}
const success: Payment = {
  id: 20, orderId: 12, amount: 25, status: 'SUCCESS', idempotencyKey: firstKey,
  operation: 'INITIATE', failureReason: null, createdAt: '', updatedAt: '',
}

function renderCheckout() {
  return render(
    <MemoryRouter initialEntries={['/checkout/12']}>
      <Routes><Route path="/checkout/:id" element={<CheckoutPage />} /></Routes>
    </MemoryRouter>,
  )
}

describe('CheckoutPage', () => {
  beforeEach(() => {
    vi.mocked(getOrder).mockReset().mockResolvedValue(pendingOrder)
    vi.mocked(getPayment).mockReset().mockResolvedValue(null)
    vi.mocked(initiatePayment).mockReset()
    vi.mocked(retryPayment).mockReset()
    vi.spyOn(crypto, 'randomUUID').mockReturnValueOnce(firstKey).mockReturnValueOnce(secondKey)
  })

  afterEach(() => vi.restoreAllMocks())

  it('reuses the original key after an uncertain request and page reload', async () => {
    vi.mocked(initiatePayment).mockRejectedValueOnce(new Error('Connection interrupted'))
      .mockResolvedValueOnce(success)
    const first = renderCheckout()
    fireEvent.click(await screen.findByRole('button', { name: 'Simulate payment' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Retry the same request')
    expect(initiatePayment).toHaveBeenCalledWith(12, 'SUCCESS', firstKey)
    first.unmount()

    renderCheckout()
    fireEvent.click(await screen.findByRole('button', { name: 'Retry same request' }))
    await waitFor(() => expect(initiatePayment).toHaveBeenCalledTimes(2))
    expect(initiatePayment).toHaveBeenLastCalledWith(12, 'SUCCESS', firstKey)
    expect(await screen.findByText('SUCCESS', { selector: 'strong' })).toBeInTheDocument()
    expect(sessionStorage.getItem('ecommerce.pendingPayment:buyer%40example.com:12')).toBeNull()
  })

  it('uses a new key and retry endpoint after a known failed payment', async () => {
    vi.mocked(initiatePayment).mockResolvedValue({
      ...success, status: 'FAILED', failureReason: 'Simulated payment failure',
    })
    vi.mocked(retryPayment).mockResolvedValue({
      ...success, id: 21, idempotencyKey: secondKey, operation: 'RETRY',
    })
    renderCheckout()
    fireEvent.change(await screen.findByLabelText('Simulated outcome'), { target: { value: 'FAILED' } })
    fireEvent.click(screen.getByRole('button', { name: 'Simulate payment' }))
    expect(await screen.findByText('Simulated payment failure')).toBeInTheDocument()
    fireEvent.change(screen.getByLabelText('Simulated outcome'), { target: { value: 'SUCCESS' } })
    fireEvent.click(screen.getByRole('button', { name: 'Retry payment' }))
    await waitFor(() => expect(retryPayment).toHaveBeenCalledWith(12, 'SUCCESS', secondKey))
    expect(await screen.findByText('SUCCESS', { selector: 'strong' })).toBeInTheDocument()
  })

  it('does not offer payment if loading the payment state fails', async () => {
    vi.mocked(getPayment).mockRejectedValue(new Error('Payment service unavailable'))
    renderCheckout()
    expect(await screen.findByRole('alert')).toHaveTextContent('Payment service unavailable')
    expect(screen.queryByRole('button', { name: 'Simulate payment' })).not.toBeInTheDocument()
  })

  it('reconciles an unconfirmed request from the saved server result without paying twice', async () => {
    sessionStorage.setItem('ecommerce.pendingPayment:buyer%40example.com:12', JSON.stringify({
      orderId: 12, key: firstKey, mode: 'SUCCESS', operation: 'INITIATE',
    }))
    vi.mocked(getOrder).mockResolvedValue({ ...pendingOrder, status: 'CONFIRMED' })
    vi.mocked(getPayment).mockResolvedValue(success)
    renderCheckout()
    expect(await screen.findByText('SUCCESS', { selector: 'strong' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Retry same request' })).not.toBeInTheDocument()
    expect(initiatePayment).not.toHaveBeenCalled()
    expect(sessionStorage.getItem('ecommerce.pendingPayment:buyer%40example.com:12')).toBeNull()
  })

  it('blocks payment when a saved attempt is corrupt', async () => {
    sessionStorage.setItem('ecommerce.pendingPayment:buyer%40example.com:12', 'not-json')
    renderCheckout()
    expect(await screen.findByRole('alert')).toHaveTextContent('Saved payment attempt is invalid')
    expect(screen.queryByRole('button', { name: 'Simulate payment' })).not.toBeInTheDocument()
    expect(initiatePayment).not.toHaveBeenCalled()
  })
})
