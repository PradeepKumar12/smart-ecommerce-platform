import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../../shared/auth/useAuth'

export default function AdminLayout() {
  const { session, signOut } = useAuth()
  const navigate = useNavigate()

  function handleSignOut() {
    signOut()
    navigate('/admin/login')
  }

  return (
    <section className="admin-shell">
      <aside className="admin-sidebar">
        <Link className="admin-brand" to="/admin">NOVA Admin</Link>
        <nav className="admin-nav" aria-label="Admin navigation">
          <NavLink to="/admin" end>Overview</NavLink>
          <NavLink to="/admin/customers">Customers</NavLink>
          <NavLink to="/admin/sellers">Sellers</NavLink>
          <NavLink to="/admin/products">Products</NavLink>
          <NavLink to="/admin/inventory">Inventory</NavLink>
          <NavLink to="/admin/orders">Orders</NavLink>
          <NavLink to="/admin/payments">Payments</NavLink>
          <NavLink to="/admin/reports">Revenue reports</NavLink>
        </nav>
      </aside>
      <div className="admin-content">
        <header className="admin-toolbar">
          <span>{session?.email}</span>
          <button type="button" className="button button-outline button-small" onClick={handleSignOut}>
            Sign out
          </button>
        </header>
        <Outlet />
      </div>
    </section>
  )
}
