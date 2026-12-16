import api from '../../shared/api/client'

export interface AdminPage<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface AdminPageParams {
  page: number
  size: number
}

export interface AdminUser {
  id: number
  firstName: string
  lastName: string
  email: string
  role: 'CUSTOMER' | 'SELLER' | 'ADMIN'
  enabled: boolean
  createdAt: string
}

export type AdminSellerStatus = 'ACTIVE' | 'SUSPENDED'

export interface AdminSeller {
  userId: number
  email: string
  storeName: string
  status: AdminSellerStatus
  enabled: boolean
}

export interface AdminProduct {
  id: number
  name: string
  description: string | null
  price: number
  stockQuantity: number
  sellerId: number | null
  active: boolean
  createdAt: string
}

export type AdminOrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'

export interface AdminOrderItem {
  id: number
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export interface AdminOrder {
  id: number
  userId: number
  status: AdminOrderStatus
  totalAmount: number
  createdAt: string
  updatedAt: string
  items: AdminOrderItem[]
}

export type AdminPaymentStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED'
export type AdminPaymentOperation = 'INITIATE' | 'RETRY' | 'REFUND'

export interface AdminPayment {
  id: number
  orderId: number
  amount: number
  status: AdminPaymentStatus
  idempotencyKey: string
  operation: AdminPaymentOperation
  failureReason: string | null
  createdAt: string
  updatedAt: string
}

export interface AdminSales {
  grossSales: number
  refunds: number
  netRevenue: number
  dailySales: Record<string, number>
  monthlySales: Record<string, number>
  sellerNetRevenue: Record<string, number>
}

export interface AdminDateFilter extends AdminPageParams {
  status?: string
  operation?: string
  from?: string
  to?: string
}

export async function getCustomers(params: AdminPageParams): Promise<AdminPage<AdminUser>> {
  const response = await api.get<AdminPage<AdminUser>>('/admin/customers', { params })
  return response.data
}

export async function setCustomerEnabled(id: number, enabled: boolean): Promise<AdminUser> {
  const response = await api.put<AdminUser>(`/admin/customers/${id}/status`, { enabled })
  return response.data
}

export async function getSellers(params: AdminPageParams): Promise<AdminPage<AdminSeller>> {
  const response = await api.get<AdminPage<AdminSeller>>('/admin/sellers', { params })
  return response.data
}

export async function setSellerEnabled(id: number, enabled: boolean): Promise<AdminSeller> {
  const response = await api.put<AdminSeller>(`/admin/sellers/${id}/status`, { enabled })
  return response.data
}

export async function getProducts(params: AdminPageParams): Promise<AdminPage<AdminProduct>> {
  const response = await api.get<AdminPage<AdminProduct>>('/admin/products', { params })
  return response.data
}

export async function setProductActive(id: number, enabled: boolean): Promise<AdminProduct> {
  const response = await api.put<AdminProduct>(`/admin/products/${id}/status`, { enabled })
  return response.data
}

export async function deleteProduct(id: number): Promise<void> {
  await api.delete(`/admin/products/${id}`)
}

export async function getLowStock(
  params: AdminPageParams & { threshold: number },
): Promise<AdminPage<AdminProduct>> {
  const response = await api.get<AdminPage<AdminProduct>>('/admin/inventory/low-stock', { params })
  return response.data
}

export async function getOrders(params: AdminDateFilter): Promise<AdminPage<AdminOrder>> {
  const response = await api.get<AdminPage<AdminOrder>>('/admin/orders', { params })
  return response.data
}

export async function getPayments(params: AdminDateFilter): Promise<AdminPage<AdminPayment>> {
  const response = await api.get<AdminPage<AdminPayment>>('/admin/payments', { params })
  return response.data
}

export async function refundPayment(orderId: number, idempotencyKey: string): Promise<AdminPayment> {
  const response = await api.post<AdminPayment>(
    `/admin/payments/${orderId}/refund`,
    null,
    { headers: { 'Idempotency-Key': idempotencyKey } },
  )
  return response.data
}

export async function getPlatformSales(): Promise<AdminSales> {
  const response = await api.get<AdminSales>('/admin/reports/sales')
  return response.data
}
