import { lazy, Suspense, type ComponentType } from 'react'
import { BrowserRouter, Link, Navigate, NavLink, Route, Routes, useLocation, useNavigate, useParams } from 'react-router-dom'
import { AuthProvider } from './shared/auth/AuthProvider'
import { useAuth } from './shared/auth/useAuth'
import RequireAuth from './shared/components/RequireAuth'
import SessionExpiryRedirect from './shared/components/SessionExpiryRedirect'
import RequireSellerRole from './seller/components/RequireSellerRole'
import SellerLayout from './seller/components/SellerLayout'
import RequireAdminRole from './admin/components/RequireAdminRole'
import AdminLayout from './admin/components/AdminLayout'
import './App.css'

const CartPage = lazy(() => import('./customer/pages/CartPage'))
const CheckoutPage = lazy(() => import('./customer/pages/CheckoutPage'))
const LoginPage = lazy(() => import('./customer/pages/LoginPage'))
const OrderDetailsPage = lazy(() => import('./customer/pages/OrderDetailsPage'))
const OrdersPage = lazy(() => import('./customer/pages/OrdersPage'))
const ProductDetailsPage = lazy(() => import('./customer/pages/ProductDetailsPage'))
const ProductsPage = lazy(() => import('./customer/pages/ProductsPage'))
const ProfilePage = lazy(() => import('./customer/pages/ProfilePage'))
const RegisterPage = lazy(() => import('./customer/pages/RegisterPage'))
const SellerDashboardPage = lazy(() => import('./seller/pages/SellerDashboardPage'))
const SellerInventoryPage = lazy(() => import('./seller/pages/SellerInventoryPage'))
const SellerLoginPage = lazy(() => import('./seller/pages/SellerLoginPage'))
const SellerOrdersPage = lazy(() => import('./seller/pages/SellerOrdersPage'))
const SellerProductsPage = lazy(() => import('./seller/pages/SellerProductsPage'))
const SellerRegisterPage = lazy(() => import('./seller/pages/SellerRegisterPage'))
const SellerReportsPage = lazy(() => import('./seller/pages/SellerReportsPage'))
const AdminLoginPage = lazy(() => import('./admin/pages/AdminLoginPage'))
const AdminDashboardPage = lazy(() => import('./admin/pages/AdminDashboardPage'))
const AdminCustomersPage = lazy(() => import('./admin/pages/AdminCustomersPage'))
const AdminSellersPage = lazy(() => import('./admin/pages/AdminSellersPage'))
const AdminProductsPage = lazy(() => import('./admin/pages/AdminProductsPage'))
const AdminInventoryPage = lazy(() => import('./admin/pages/AdminInventoryPage'))
const AdminOrdersPage = lazy(() => import('./admin/pages/AdminOrdersPage'))
const AdminPaymentsPage = lazy(() => import('./admin/pages/AdminPaymentsPage'))
const AdminReportsPage = lazy(() => import('./admin/pages/AdminReportsPage'))

function KeyedResource({ component: Component }: { component: ComponentType }) {
  const { id } = useParams()
  const { session } = useAuth()
  return <Component key={`${id ?? ''}:${session?.email ?? ''}`} />
}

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
              {session.role === 'SELLER' && (
                <NavLink to="/seller" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                  Seller Center
                </NavLink>
              )}
              <NavLink to="/cart" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                Your bag
              </NavLink>
              <NavLink to="/orders" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                Orders
              </NavLink>
              <NavLink to="/profile" className={({ isActive }) => `nav-link${isActive ? ' is-active' : ''}`}>
                Profile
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
  const location = useLocation()
  const isAdminArea = location.pathname.startsWith('/admin')

  return (
    <div className="app-shell">
      <SessionExpiryRedirect />
      {!isAdminArea && <Header />}
      <main className="app-main">
        <Suspense fallback={<div role="status">Loading page...</div>}>
          <Routes>
            <Route path="/" element={<Navigate to="/products" replace />} />
            <Route path="/admin/login" element={<AdminLoginPage />} />
            <Route element={<RequireAdminRole />}>
              <Route path="/admin" element={<AdminLayout />}>
                <Route index element={<AdminDashboardPage />} />
                <Route path="customers" element={<AdminCustomersPage />} />
                <Route path="sellers" element={<AdminSellersPage />} />
                <Route path="products" element={<AdminProductsPage />} />
                <Route path="inventory" element={<AdminInventoryPage />} />
                <Route path="orders" element={<AdminOrdersPage />} />
                <Route path="payments" element={<AdminPaymentsPage />} />
                <Route path="reports" element={<AdminReportsPage />} />
              </Route>
            </Route>
            <Route path="/products" element={<ProductsPage />} />
            <Route path="/products/:id" element={<KeyedResource component={ProductDetailsPage} />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/seller/login" element={<SellerLoginPage />} />
            <Route path="/seller/register" element={<SellerRegisterPage />} />
            <Route element={<RequireSellerRole />}>
              <Route path="/seller" element={<SellerLayout />}>
                <Route index element={<SellerDashboardPage />} />
                <Route path="products" element={<SellerProductsPage />} />
                <Route path="inventory" element={<SellerInventoryPage />} />
                <Route path="orders" element={<SellerOrdersPage />} />
                <Route path="reports" element={<SellerReportsPage />} />
              </Route>
            </Route>
            <Route element={<RequireAuth />}>
              <Route path="/cart" element={<CartPage />} />
              <Route path="/checkout/:id" element={<KeyedResource component={CheckoutPage} />} />
              <Route path="/orders" element={<OrdersPage />} />
              <Route path="/orders/:id" element={<KeyedResource component={OrderDetailsPage} />} />
              <Route path="/profile" element={<ProfilePage />} />
            </Route>
            <Route path="*" element={<Navigate to="/products" replace />} />
          </Routes>
        </Suspense>
      </main>
      {!isAdminArea && (
        <footer className="site-footer">
          <Link className="footer-brand" to="/products">NOVA MARKET</Link>
          <span>Thoughtful finds for the everyday.</span>
          <span>© NOVA Market</span>
        </footer>
      )}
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
