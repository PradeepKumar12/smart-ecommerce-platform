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
