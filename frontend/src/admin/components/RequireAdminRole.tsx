import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../../shared/auth/useAuth'

export default function RequireAdminRole() {
  const { session } = useAuth()
  const location = useLocation()

  if (!session) {
    return <Navigate to="/admin/login" replace state={{ from: location }} />
  }
  if (session.role !== 'ADMIN') {
    return <Navigate to="/products" replace />
  }
  return <Outlet />
}
