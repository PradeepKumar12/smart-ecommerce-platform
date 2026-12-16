import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import SummaryCard from './SummaryCard'

describe('SummaryCard', () => {
  it('renders a dashboard summary label and value', () => {
    render(<SummaryCard label="Net revenue" value="₹12,500.00" detail="After refunds" />)
    expect(screen.getByText('Net revenue')).toBeInTheDocument()
    expect(screen.getByText('₹12,500.00')).toBeInTheDocument()
    expect(screen.getByText('After refunds')).toBeInTheDocument()
  })
})
