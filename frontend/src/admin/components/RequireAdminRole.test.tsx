import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import RequireAdminRole from './RequireAdminRole'

const auth = vi.hoisted(() => ({ session: vi.fn() }))
vi.mock('../../shared/auth/useAuth', () => ({ useAuth: () => ({ session: auth.session() }) }))

function renderGuard(initialEntry = '/admin') {
  return render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <Routes>
        <Route path="/admin/login" element={<div>Admin login</div>} />
        <Route path="/products" element={<div>Shop</div>} />
        <Route element={<RequireAdminRole />}>
          <Route path="/admin" element={<div>Admin area</div>} />
        </Route>
      </Routes>
    </MemoryRouter>,
  )
}

describe('RequireAdminRole', () => {
  beforeEach(() => auth.session.mockReturnValue(null))

  it('redirects guests to admin login', () => {
    renderGuard()
    expect(screen.getByText('Admin login')).toBeInTheDocument()
  })

  it('redirects non-admin users and allows admins', () => {
    auth.session.mockReturnValue({ token: 'token', email: 'buyer@example.com', role: 'CUSTOMER' })
    const customer = renderGuard()
    expect(screen.getByText('Shop')).toBeInTheDocument()
    customer.unmount()

    auth.session.mockReturnValue({ token: 'token', email: 'admin@example.com', role: 'ADMIN' })
    renderGuard()
    expect(screen.getByText('Admin area')).toBeInTheDocument()
  })
})
