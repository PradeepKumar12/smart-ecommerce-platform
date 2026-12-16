import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import LowStockList from './LowStockList'

describe('LowStockList', () => {
  it('shows an empty state', () => {
    render(<LowStockList products={[]} />)
    expect(screen.getByText('No low-stock products.')).toBeInTheDocument()
  })

  it('shows low-stock product quantities', () => {
    render(<LowStockList products={[{
      id: 1,
      name: 'Desk Lamp',
      description: null,
      price: 1499,
      stockQuantity: 2,
    }]} />)
    expect(screen.getByText('Desk Lamp')).toBeInTheDocument()
    expect(screen.getByText('2 left')).toBeInTheDocument()
  })
})
