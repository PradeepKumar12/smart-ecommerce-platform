import axios from 'axios'
import type { ApiErrorResponse, ApiSuccessResponse } from '../types'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('ecommerce.accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => {
    response.data = unwrapApiResponse(response.data)
    return response
  },
  (error: unknown) => {
    const token = sessionStorage.getItem('ecommerce.accessToken')
    if (
      axios.isAxiosError<ApiErrorResponse>(error) &&
      error.response?.status === 401 &&
      token &&
      error.config?.headers?.Authorization === `Bearer ${token}`
    ) {
      sessionStorage.removeItem('ecommerce.accessToken')
      sessionStorage.removeItem('ecommerce.email')
      sessionStorage.removeItem('ecommerce.role')
      window.dispatchEvent(new Event('ecommerce:session-expired'))
    }
    return Promise.reject(error)
  },
)

export function unwrapApiResponse(value: unknown): unknown {
  if (isApiSuccessResponse(value)) {
    return value.data
  }
  return value
}

function isApiSuccessResponse(value: unknown): value is ApiSuccessResponse<unknown> {
  return (
    typeof value === 'object' &&
    value !== null &&
    'success' in value &&
    value.success === true &&
    'data' in value &&
    'timestamp' in value
  )
}

export function getErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    const apiMessage = error.response?.data?.message
    if (apiMessage) return apiMessage

    const fieldMessage = Object.values(error.response?.data?.fieldErrors ?? {})[0]
    if (fieldMessage) return fieldMessage

    return fallback
  }

  return error instanceof Error ? error.message : fallback
}

export default api
