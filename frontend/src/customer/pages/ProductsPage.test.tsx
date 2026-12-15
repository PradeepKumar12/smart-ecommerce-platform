import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../shared/auth/AuthProvider'
import { searchProducts } from '../../shared/api/products'
import type { ProductSearchResponse } from '../../shared/types'
import ProductsPage from './ProductsPage'

vi.mock('../../shared/api/products', () => ({
  searchProducts: vi.fn(),
}))

const response: ProductSearchResponse = {
  content: [{
    id: 17,
    name: 'Field Notes Lamp',
    description: 'A warm little reading light.',
    price: 42.5,
    stockQuantity: 4,
    createdAt: '2026-01-01T10:00:00',
    updatedAt: '2026-01-01T10:00:00',
  }],
  page: 0,
  size: 8,
  totalElements: 1,
  totalPages: 1,
  first: true,
  last: true,
}

function renderProductsPage() {
  return render(
    <AuthProvider>
      <MemoryRouter>
        <ProductsPage />
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('ProductsPage', () => {
  beforeEach(() => {
    vi.mocked(searchProducts).mockResolvedValue(response)
  })

  it('renders products and submits name filters to the search service', async () => {
    renderProductsPage()

    expect(await screen.findByRole('heading', { name: 'Field Notes Lamp' })).toBeInTheDocument()

    fireEvent.change(screen.getByRole('textbox', { name: 'Search products' }), {
      target: { value: 'lamp' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Search' }))

    await waitFor(() => {
      expect(searchProducts).toHaveBeenLastCalledWith(expect.objectContaining({
        name: 'lamp',
        page: 0,
        size: 8,
      }))
    })
  })
})
