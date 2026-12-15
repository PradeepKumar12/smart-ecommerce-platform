import api from './client'
import type { Order } from '../types'

export async function getOrders(): Promise<Order[]> {
  const response = await api.get<Order[]>('/orders')
  return response.data
}

export async function checkout(): Promise<Order> {
  const response = await api.post<Order>('/orders/checkout')
  return response.data
}

export async function getOrder(id: number): Promise<Order> {
  const response = await api.get<Order>(`/orders/${id}`)
  return response.data
}

export async function cancelOrder(id: number): Promise<Order> {
  const response = await api.put<Order>(`/orders/${id}/status`, { status: 'CANCELLED' })
  return response.data
}
