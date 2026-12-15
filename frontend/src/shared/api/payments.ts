import axios from 'axios'
import api from './client'
import type { ApiErrorResponse, Payment, SimulationMode } from '../types'

export async function getPayment(orderId: number): Promise<Payment | null> {
  try {
    const response = await api.get<Payment>(`/payments/${orderId}`)
    return response.data
  } catch (error) {
    if (axios.isAxiosError<ApiErrorResponse>(error)
      && error.response?.status === 404
      && error.response.data?.message === `Payment not found for order id: ${orderId}`) {
      return null
    }
    throw error
  }
}

export async function initiatePayment(
  orderId: number, simulationMode: SimulationMode, key: string,
): Promise<Payment> {
  const response = await api.post<Payment>('/payments', { orderId, simulationMode }, {
    headers: { 'Idempotency-Key': key },
  })
  return response.data
}

export async function retryPayment(
  orderId: number, simulationMode: SimulationMode, key: string,
): Promise<Payment> {
  const response = await api.post<Payment>(`/payments/${orderId}/retry`, { simulationMode }, {
    headers: { 'Idempotency-Key': key },
  })
  return response.data
}
