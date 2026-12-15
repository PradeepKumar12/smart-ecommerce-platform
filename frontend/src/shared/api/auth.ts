import api from './client'
import type { AuthResponse, UserResponse } from '../types'

export interface RegisterRequest {
  firstName: string
  lastName: string
  email: string
  password: string
}

export async function login(email: string, password: string): Promise<AuthResponse> {
  const response = await api.post<AuthResponse>('/auth/login', { email, password })
  return response.data
}

export async function register(request: RegisterRequest): Promise<UserResponse> {
  const response = await api.post<UserResponse>('/auth/register', request)
  return response.data
}

export async function getCurrentUser(): Promise<UserResponse> {
  const response = await api.get<UserResponse>('/auth/me')
  return response.data
}
