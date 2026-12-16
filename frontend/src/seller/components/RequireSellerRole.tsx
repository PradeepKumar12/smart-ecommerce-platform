import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../shared/auth/useAuth'

export default function RequireSellerRole() {
  const { session } = useAuth()
  const location = useLocation()

  if (!session) {
    return <Navigate to="/seller/login" replace state={{ from: location }} />
  }
  if (session.role !== 'SELLER') {
    return <Navigate to="/products" replace />
  }
  return <Outlet />
}
