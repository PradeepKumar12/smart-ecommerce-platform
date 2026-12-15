import type { SimulationMode } from '../shared/types'

export interface PaymentAttempt {
  orderId: number
  key: string
  mode: SimulationMode
  operation: 'INITIATE' | 'RETRY'
}

function storageKey(email: string, orderId: number): string {
  return `ecommerce.pendingPayment:${encodeURIComponent(email)}:${orderId}`
}

export function readPaymentAttempt(email: string, orderId: number): PaymentAttempt | null {
  const raw = sessionStorage.getItem(storageKey(email, orderId))
  if (raw === null) return null
  let value: unknown
  try {
    value = JSON.parse(raw)
  } catch {
    throw new Error('Saved payment attempt is invalid. Check your order history before continuing.')
  }
  if (typeof value !== 'object' || value === null
    || !('orderId' in value) || value.orderId !== orderId
    || !('key' in value) || typeof value.key !== 'string' || !/^[A-Za-z0-9_-]{1,100}$/.test(value.key)
    || !('mode' in value) || (value.mode !== 'SUCCESS' && value.mode !== 'FAILED')
    || !('operation' in value) || (value.operation !== 'INITIATE' && value.operation !== 'RETRY')) {
    throw new Error('Saved payment attempt is invalid. Check your order history before continuing.')
  }
  return { orderId, key: value.key, mode: value.mode, operation: value.operation }
}

export function savePaymentAttempt(email: string, attempt: PaymentAttempt): void {
  sessionStorage.setItem(storageKey(email, attempt.orderId), JSON.stringify(attempt))
}

export function clearPaymentAttempt(email: string, orderId: number): void {
  sessionStorage.removeItem(storageKey(email, orderId))
}
