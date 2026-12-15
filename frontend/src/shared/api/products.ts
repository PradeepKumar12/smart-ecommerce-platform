import api from './client'
import type { Product, ProductSearchParams, ProductSearchResponse } from '../types'

export async function searchProducts(
  params: ProductSearchParams,
): Promise<ProductSearchResponse> {
  const response = await api.get<ProductSearchResponse>('/products/search', { params })
  return response.data
}

export async function getProduct(id: number): Promise<Product> {
  const response = await api.get<Product>(`/products/${id}`)
  return response.data
}
