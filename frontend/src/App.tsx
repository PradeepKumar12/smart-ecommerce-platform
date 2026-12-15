import { BrowserRouter, Link, Navigate, NavLink, Route, Routes, useNavigate } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider'
import { useAuth } from './auth/useAuth'
import RequireAuth from './components/RequireAuth'
import CartPage from './pages/CartPage'
import LoginPage from './pages/LoginPage'
import OrdersPage from './pages/OrdersPage'
import ProductsPage from './pages/ProductsPage'
import RegisterPage from './pages/RegisterPage'
import './App.css'

function Header() {
  const { session, signOut } = useAuth()
  const navigate = useNavigate()

  function handleSignOut() {
    signOut()
    navigate('/products')
  }

  return (
    <header className="site-header">
      <div className="header-inner">
        <Link className="brand" to="/products" aria-label="NOVA Market home">
          <span className="brand-mark">N</span>
          <span>NOVA<span className="brand-light">MARKET</span></span>
        </Link>
        <nav className="main-nav" aria-label="Main navigation">
          <NavLink to="/products" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
            Shop
          </NavLink>
          {session && (
            <>
              <NavLink to="/cart" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                Your bag
              </NavLink>
              <NavLink to="/orders" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                Orders
              </NavLink>
            </>
          )}
        </nav>
        <div className="account-nav">
          {session ? (
            <>
              <span className="account-email">{session.email}</span>
              <button className="button button-outline button-signout" type="button" onClick={handleSignOut}>
                Sign out
              </button>
            </>
          ) : (
            <>
              <Link className="sign-in-link" to="/login">Sign in</Link>
              <Link className="button button-dark button-account" to="/register">Join NOVA</Link>
            </>
          )}
        </div>
      </div>
    </header>
  )
}

function AppLayout() {
  return (
    <div className="app-shell">
      <Header />
      <main className="app-main">
        <Routes>
          <Route path="/" element={<Navigate to="/products" replace />} />
          <Route path="/products" element={<ProductsPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route element={<RequireAuth />}>
            <Route path="/cart" element={<CartPage />} />
            <Route path="/orders" element={<OrdersPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/products" replace />} />
        </Routes>
      </main>
      <footer className="site-footer">
        <Link className="footer-brand" to="/products">NOVA MARKET</Link>
        <span>Thoughtful finds for the everyday.</span>
        <span>© NOVA Market</span>
      </footer>
    </div>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppLayout />
      </BrowserRouter>
    </AuthProvider>
  )
}
