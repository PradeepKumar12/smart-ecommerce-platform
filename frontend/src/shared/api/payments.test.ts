import { afterEach, describe, expect, it, vi } from 'vitest'
import api from './client'
import { getPayment, initiatePayment, retryPayment } from './payments'

describe('payment API', () => {
  afterEach(() => vi.restoreAllMocks())

  it('sends the idempotency key as a header for initiation and retry', async () => {
    const post = vi.spyOn(api, 'post').mockResolvedValue({ data: { status: 'SUCCESS' } })
    await initiatePayment(12, 'SUCCESS', 'payment-key')
    await retryPayment(12, 'FAILED', 'retry-key')
    expect(post).toHaveBeenNthCalledWith(1, '/payments', { orderId: 12, simulationMode: 'SUCCESS' }, {
      headers: { 'Idempotency-Key': 'payment-key' },
    })
    expect(post).toHaveBeenNthCalledWith(2, '/payments/12/retry', { simulationMode: 'FAILED' }, {
      headers: { 'Idempotency-Key': 'retry-key' },
    })
  })

  it('only treats the payment-specific not-found response as an absent payment', async () => {
    const get = vi.spyOn(api, 'get')
    get.mockRejectedValueOnce({
      isAxiosError: true,
      response: { status: 404, data: { message: 'Payment not found for order id: 12' } },
    })
    const missingOrder = {
      isAxiosError: true,
      response: { status: 404, data: { message: 'Order not found' } },
    }
    get.mockRejectedValueOnce(missingOrder)
    await expect(getPayment(12)).resolves.toBeNull()
    await expect(getPayment(12)).rejects.toBe(missingOrder)
  })
})
