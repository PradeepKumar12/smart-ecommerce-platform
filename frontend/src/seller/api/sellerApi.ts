import api from '../../shared/api/client'

export type SellerStatus = 'ACTIVE' | 'SUSPENDED'
export type SellerOrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'

export interface SellerProfile {
  id: number
  userId: number
  storeName: string
  status: SellerStatus
  createdAt: string
  updatedAt: string
}

export interface SellerProduct {
  id: number
  name: string
  description: string | null
  price: number
  stockQuantity: number
}

export interface SellerProductRequest {
  name: string
  description?: string
  price: number
  stockQuantity: number
}

export interface SellerOrderItem {
  id: number
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface SellerOrder {
  id: number
  status: SellerOrderStatus
  sellerSubtotal: number
  createdAt: string
  items: SellerOrderItem[]
}

export interface SellerSales {
  totalOrders: number
  soldQuantity: number
  grossSales: number
  dailySales: Record<string, number>
  monthlySales: Record<string, number>
}

export interface SellerEarnings {
  grossSales: number
  refunds: number
  netRevenue: number
}

export interface SellerRegisterRequest {
  firstName: string
  lastName: string
  email: string
  password: string
  storeName: string
}

export async function registerSeller(request: SellerRegisterRequest): Promise<SellerProfile> {
  const response = await api.post<SellerProfile>('/seller/register', request)
  return response.data
}

export async function getSellerProfile(): Promise<SellerProfile> {
  const response = await api.get<SellerProfile>('/seller/profile')
  return response.data
}

export async function updateSellerProfile(storeName: string): Promise<SellerProfile> {
  const response = await api.put<SellerProfile>('/seller/profile', { storeName })
  return response.data
}

export async function getSellerProducts(): Promise<SellerProduct[]> {
  const response = await api.get<SellerProduct[]>('/seller/products')
  return response.data
}

export async function createSellerProduct(request: SellerProductRequest): Promise<SellerProduct> {
  const response = await api.post<SellerProduct>('/seller/products', request)
  return response.data
}

export async function updateSellerProduct(
  productId: number,
  request: SellerProductRequest,
): Promise<SellerProduct> {
  const response = await api.put<SellerProduct>(`/seller/products/${productId}`, request)
  return response.data
}

export async function deleteSellerProduct(productId: number): Promise<void> {
  await api.delete(`/seller/products/${productId}`)
}

export async function updateSellerStock(
  productId: number,
  stockQuantity: number,
): Promise<SellerProduct> {
  const response = await api.put<SellerProduct>(`/seller/inventory/${productId}`, { stockQuantity })
  return response.data
}

export async function getLowStock(threshold = 10): Promise<SellerProduct[]> {
  const response = await api.get<SellerProduct[]>('/seller/inventory/low-stock', {
    params: { threshold },
  })
  return response.data
}

export async function getSellerOrders(): Promise<SellerOrder[]> {
  const response = await api.get<SellerOrder[]>('/seller/orders')
  return response.data
}

export async function getSellerSales(): Promise<SellerSales> {
  const response = await api.get<SellerSales>('/seller/sales')
  return response.data
}

export async function getSellerEarnings(): Promise<SellerEarnings> {
  const response = await api.get<SellerEarnings>('/seller/earnings')
  return response.data
}
