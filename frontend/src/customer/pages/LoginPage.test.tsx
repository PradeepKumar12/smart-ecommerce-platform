import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import LoginPage from './LoginPage'

const auth = vi.hoisted(() => ({ signIn: vi.fn() }))
vi.mock('../../shared/auth/useAuth', () => ({
  useAuth: () => ({ session: null, signIn: auth.signIn }),
}))

describe('LoginPage', () => {
  it('submits credentials and returns to the protected page', async () => {
    auth.signIn.mockResolvedValue(undefined)
    render(
      <MemoryRouter initialEntries={[{ pathname: '/login', state: { from: { pathname: '/cart' } } }]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/cart" element={<div>Cart destination</div>} />
        </Routes>
      </MemoryRouter>,
    )
    fireEvent.change(screen.getByLabelText('Email address'), { target: { value: 'buyer@example.com' } })
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'example-password' } })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
    await waitFor(() => expect(auth.signIn).toHaveBeenCalledWith('buyer@example.com', 'example-password'))
    expect(await screen.findByText('Cart destination')).toBeInTheDocument()
  })

  it('shows a sign-in failure without navigating', async () => {
    auth.signIn.mockRejectedValue(new Error('Invalid credentials'))
    render(<MemoryRouter><LoginPage /></MemoryRouter>)
    fireEvent.change(screen.getByLabelText('Email address'), { target: { value: 'buyer@example.com' } })
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'wrong-password' } })
    fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid credentials')
  })
})
