import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import RequireSellerRole from './RequireSellerRole'

const auth = vi.hoisted(() => ({ session: vi.fn() }))
vi.mock('../../shared/auth/useAuth', () => ({ useAuth: () => ({ session: auth.session() }) }))

describe('RequireSellerRole', () => {
  beforeEach(() => auth.session.mockReturnValue(null))

  it('redirects guests to seller login', () => {
    render(
      <MemoryRouter initialEntries={['/seller']}>
        <Routes>
          <Route path="/seller/login" element={<div>Seller login</div>} />
          <Route element={<RequireSellerRole />}><Route path="/seller" element={<div>Seller area</div>} /></Route>
        </Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Seller login')).toBeInTheDocument()
  })

  it('redirects customers and allows sellers', () => {
    auth.session.mockReturnValue({ token: 'token', email: 'buyer@example.com', role: 'CUSTOMER' })
    const customer = render(
      <MemoryRouter initialEntries={['/seller']}>
        <Routes>
          <Route path="/products" element={<div>Shop</div>} />
          <Route element={<RequireSellerRole />}><Route path="/seller" element={<div>Seller area</div>} /></Route>
        </Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Shop')).toBeInTheDocument()
    customer.unmount()

    auth.session.mockReturnValue({ token: 'token', email: 'seller@example.com', role: 'SELLER' })
    render(
      <MemoryRouter initialEntries={['/seller']}>
        <Routes><Route element={<RequireSellerRole />}><Route path="/seller" element={<div>Seller area</div>} /></Route></Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Seller area')).toBeInTheDocument()
  })
})
