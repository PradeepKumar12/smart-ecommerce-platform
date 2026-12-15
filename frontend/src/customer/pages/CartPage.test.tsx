import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { getCart, updateCartItem } from '../../shared/api/cart'
import { checkout } from '../../shared/api/orders'
import CartPage from './CartPage'

vi.mock('../../shared/api/cart', () => ({
  getCart: vi.fn(), updateCartItem: vi.fn(), removeCartItem: vi.fn(),
}))
vi.mock('../../shared/api/orders', () => ({ checkout: vi.fn() }))

const cart = {
  cartId: 1, userId: 2, total: 25,
  items: [{ itemId: 3, productId: 4, productName: 'Lamp', price: 25, quantity: 1, subtotal: 25 }],
}

describe('CartPage', () => {
  beforeEach(() => vi.mocked(getCart).mockResolvedValue(cart))

  it('updates quantity and moves a created order to payment checkout', async () => {
    vi.mocked(updateCartItem).mockResolvedValue({
      ...cart, total: 50, items: [{ ...cart.items[0], quantity: 2, subtotal: 50 }],
    })
    vi.mocked(checkout).mockResolvedValue({
      id: 12, userId: 2, status: 'PENDING', totalAmount: 50,
      createdAt: '', updatedAt: '', items: [],
    })
    render(
      <MemoryRouter initialEntries={['/cart']}>
        <Routes>
          <Route path="/cart" element={<CartPage />} />
          <Route path="/checkout/:id" element={<div>Payment checkout</div>} />
        </Routes>
      </MemoryRouter>,
    )
    fireEvent.click(await screen.findByRole('button', { name: 'Increase Lamp quantity' }))
    await waitFor(() => expect(updateCartItem).toHaveBeenCalledWith(4, 2))
    expect(await screen.findByText('$50.00', { selector: '.cart-item-subtotal' })).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Place order & pay' }))
    expect(await screen.findByText('Payment checkout')).toBeInTheDocument()
    expect(checkout).toHaveBeenCalledTimes(1)
  })

  it('shows an empty bag instead of checkout controls', async () => {
    vi.mocked(getCart).mockResolvedValue({ ...cart, items: [], total: 0 })
    render(<MemoryRouter><CartPage /></MemoryRouter>)
    expect(await screen.findByText('Your bag is taking a breather.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Place order & pay' })).not.toBeInTheDocument()
  })
})
