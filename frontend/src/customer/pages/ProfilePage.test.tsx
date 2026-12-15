import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { getCurrentUser } from '../../shared/api/auth'
import { AuthProvider } from '../../shared/auth/AuthProvider'
import ProfilePage from './ProfilePage'

vi.mock('../../shared/api/auth', () => ({
  getCurrentUser: vi.fn(), login: vi.fn(), register: vi.fn(),
}))

describe('ProfilePage', () => {
  beforeEach(() => {
    sessionStorage.setItem('ecommerce.accessToken', 'test-token')
    sessionStorage.setItem('ecommerce.email', 'buyer@example.com')
    sessionStorage.setItem('ecommerce.role', 'CUSTOMER')
    vi.mocked(getCurrentUser).mockReset()
  })

  it('shows the current user from the auth service', async () => {
    vi.mocked(getCurrentUser).mockResolvedValue({
      id: 7, firstName: 'Ada', lastName: 'Buyer', email: 'buyer@example.com',
      role: 'CUSTOMER', createdAt: '2026-01-01',
    })
    render(<AuthProvider><ProfilePage /></AuthProvider>)
    expect(await screen.findByText(/Ada Buyer/)).toBeInTheDocument()
    expect(screen.getByText(/buyer@example.com/)).toBeInTheDocument()
    expect(screen.getByText(/CUSTOMER/)).toBeInTheDocument()
  })

  it('shows a loading failure and lets the user retry', async () => {
    vi.mocked(getCurrentUser).mockRejectedValueOnce(new Error('Profile unavailable'))
      .mockResolvedValueOnce({
        id: 7, firstName: 'Ada', lastName: 'Buyer', email: 'buyer@example.com',
        role: 'CUSTOMER', createdAt: '2026-01-01',
      })
    render(<AuthProvider><ProfilePage /></AuthProvider>)
    expect(await screen.findByRole('alert')).toHaveTextContent('Profile unavailable')
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))
    expect(await screen.findByText(/Ada Buyer/)).toBeInTheDocument()
  })
})
