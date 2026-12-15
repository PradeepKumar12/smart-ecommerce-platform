import api from './client'
import type { ProductSearchParams, ProductSearchResponse } from '../types'

export async function searchProducts(
  params: ProductSearchParams,
): Promise<ProductSearchResponse> {
  const response = await api.get<ProductSearchResponse>('/products/search', { params })
  return response.data
}
