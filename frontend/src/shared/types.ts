export interface AuthResponse {
  token: string
  tokenType: string
  email: string
  role: string
}

export interface UserResponse {
  id: number
  firstName: string
  lastName: string
  email: string
  role: string
  createdAt: string
}

export interface Product {
  id: number
  name: string
  description: string | null
  price: number
  stockQuantity: number
  createdAt: string
  updatedAt: string
}

export interface ProductSearchParams {
  name?: string
  minPrice?: number
  maxPrice?: number
  page: number
  size: number
  sortBy: 'name' | 'price' | 'createdAt'
  sortDirection: 'asc' | 'desc'
}

export interface ProductSearchResponse {
  content: Product[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface CartItem {
  itemId: number
  productId: number
  productName: string
  price: number
  quantity: number
  subtotal: number
}

export interface CartResponse {
  cartId: number
  userId: number
  items: CartItem[]
  total: number
}

export interface OrderItem {
  id: number
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  subtotal: number
}

export type OrderStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'

export interface Order {
  id: number
  userId: number
  status: OrderStatus
  totalAmount: number
  createdAt: string
  updatedAt: string
  items: OrderItem[]
}

export type SimulationMode = 'SUCCESS' | 'FAILED'
export type PaymentStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'REFUNDED'

export interface Payment {
  id: number
  orderId: number
  amount: number
  status: PaymentStatus
  idempotencyKey: string
  operation: 'INITIATE' | 'RETRY' | 'REFUND'
  failureReason: string | null
  createdAt: string
  updatedAt: string
}

export interface ApiErrorResponse {
  message?: string
  fieldErrors?: Record<string, string>
}

export interface ApiSuccessResponse<T> {
  success: true
  timestamp: string
  data: T
}
