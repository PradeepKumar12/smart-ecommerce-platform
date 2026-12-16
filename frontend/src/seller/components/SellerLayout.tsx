import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../../shared/auth/useAuth'

export default function SellerLayout() {
  const { session, signOut } = useAuth()
  const navigate = useNavigate()

  function handleSignOut() {
    signOut()
    navigate('/seller/login')
  }

  return (
    <section className="seller-shell">
      <aside className="seller-sidebar">
        <Link className="seller-brand" to="/seller">Seller Center</Link>
        <nav className="seller-nav" aria-label="Seller navigation">
          <NavLink to="/seller" end>Overview</NavLink>
          <NavLink to="/seller/products">My products</NavLink>
          <NavLink to="/seller/inventory">Inventory</NavLink>
          <NavLink to="/seller/orders">Orders</NavLink>
          <NavLink to="/seller/reports">Sales reports</NavLink>
        </nav>
      </aside>
      <div className="seller-content">
        <header className="seller-toolbar">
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
