import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import RequireAuth from './RequireAuth'

const auth = vi.hoisted(() => ({ session: vi.fn() }))
vi.mock('../auth/useAuth', () => ({ useAuth: () => ({ session: auth.session() }) }))

function LoginDestination() {
  const { state } = useLocation()
  return <div>Sign in for {state.from.pathname}</div>
}

describe('RequireAuth', () => {
  beforeEach(() => auth.session.mockReturnValue(null))

  it('redirects guests and preserves their destination', () => {
    render(
      <MemoryRouter initialEntries={['/cart']}>
        <Routes>
          <Route path="/login" element={<LoginDestination />} />
          <Route element={<RequireAuth />}><Route path="/cart" element={<div>Protected cart</div>} /></Route>
        </Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Sign in for /cart')).toBeInTheDocument()
    expect(screen.queryByText('Protected cart')).not.toBeInTheDocument()
  })

  it('allows an authenticated session through', () => {
    auth.session.mockReturnValue({ token: 'test-token', email: 'buyer@example.com', role: 'CUSTOMER' })
    render(
      <MemoryRouter initialEntries={['/cart']}>
        <Routes><Route element={<RequireAuth />}><Route path="/cart" element={<div>Protected cart</div>} /></Route></Routes>
      </MemoryRouter>,
    )
    expect(screen.getByText('Protected cart')).toBeInTheDocument()
  })
})
