import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { cancelOrder, getOrder } from '../../shared/api/orders'
import type { Order } from '../../shared/types'
import OrderDetailsPage from './OrderDetailsPage'

vi.mock('../../shared/api/orders', () => ({ getOrder: vi.fn(), cancelOrder: vi.fn() }))

describe('OrderDetailsPage', () => {
  it('requires confirmation and explains that cancellation does not refund', async () => {
    const order: Order = {
      id: 12, userId: 7, status: 'CONFIRMED', totalAmount: 25,
      createdAt: '', updatedAt: '', items: [],
    }
    vi.mocked(getOrder).mockResolvedValue(order)
    vi.mocked(cancelOrder).mockResolvedValue({ ...order, status: 'CANCELLED' })
    render(
      <MemoryRouter initialEntries={['/orders/12']}>
        <Routes><Route path="/orders/:id" element={<OrderDetailsPage />} /></Routes>
      </MemoryRouter>,
    )
    fireEvent.click(await screen.findByRole('button', { name: 'Cancel order' }))
    expect(screen.getByText(/does not automatically refund/)).toBeInTheDocument()
    expect(cancelOrder).not.toHaveBeenCalled()
    fireEvent.click(screen.getByRole('button', { name: 'Confirm cancellation' }))
    await waitFor(() => expect(cancelOrder).toHaveBeenCalledWith(12))
    expect(await screen.findByText('CANCELLED')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancel order' })).not.toBeInTheDocument()
  })
})
