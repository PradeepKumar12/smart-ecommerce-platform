import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { getProduct } from '../../shared/api/products'
import ProductDetailsPage from './ProductDetailsPage'

vi.mock('../../shared/auth/useAuth', () => ({ useAuth: () => ({ session: null }) }))
vi.mock('../../shared/api/products', () => ({ getProduct: vi.fn() }))

describe('ProductDetailsPage', () => {
  it('shows product details and sends a signed-out buyer to login', async () => {
    vi.mocked(getProduct).mockResolvedValue({
      id: 17, name: 'Lamp', description: 'Reading light', price: 42.5,
      stockQuantity: 4, createdAt: '', updatedAt: '',
    })
    render(
      <MemoryRouter initialEntries={['/products/17']}>
        <Routes>
          <Route path="/products/:id" element={<ProductDetailsPage />} />
          <Route path="/login" element={<h1>Login page</h1>} />
        </Routes>
      </MemoryRouter>,
    )
    expect(await screen.findByRole('heading', { name: 'Lamp' })).toBeInTheDocument()
    expect(screen.getByText('Reading light')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Add to bag' }))
    expect(screen.getByRole('heading', { name: 'Login page' })).toBeInTheDocument()
  })
})
