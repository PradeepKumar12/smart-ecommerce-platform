import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import ProductForm from './ProductForm'

describe('ProductForm', () => {
  it('validates name, price and stock before submit', () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<ProductForm onSubmit={onSubmit} onCancel={vi.fn()} />)

    fireEvent.change(screen.getByLabelText('Product name'), { target: { value: 'A' } })
    fireEvent.change(screen.getByLabelText('Price'), { target: { value: '0' } })
    fireEvent.change(screen.getByLabelText('Stock quantity'), { target: { value: '-1' } })
    fireEvent.click(screen.getByRole('button', { name: 'Add product' }))

    expect(screen.getByRole('alert')).toHaveTextContent('Product name must contain')
    expect(onSubmit).not.toHaveBeenCalled()
  })

  it('submits a valid product', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined)
    render(<ProductForm onSubmit={onSubmit} onCancel={vi.fn()} />)

    fireEvent.change(screen.getByLabelText('Product name'), { target: { value: 'Desk lamp' } })
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'Warm light' } })
    fireEvent.change(screen.getByLabelText('Price'), { target: { value: '1499.50' } })
    fireEvent.change(screen.getByLabelText('Stock quantity'), { target: { value: '12' } })
    fireEvent.click(screen.getByRole('button', { name: 'Add product' }))

    expect(onSubmit).toHaveBeenCalledWith({
      name: 'Desk lamp',
      description: 'Warm light',
      price: 1499.5,
      stockQuantity: 12,
    })
  })
})
