import api from './client'
import type { CartResponse } from '../types'

export async function getCart(): Promise<CartResponse> {
  const response = await api.get<CartResponse>('/cart')
  return response.data
}

export async function addCartItem(productId: number, quantity: number): Promise<CartResponse> {
  const response = await api.post<CartResponse>('/cart/items', { productId, quantity })
  return response.data
}

export async function updateCartItem(productId: number, quantity: number): Promise<CartResponse> {
  const response = await api.put<CartResponse>(`/cart/items/${productId}`, { quantity })
  return response.data
}

export async function removeCartItem(productId: number): Promise<CartResponse> {
  const response = await api.delete<CartResponse>(`/cart/items/${productId}`)
  return response.data
}
