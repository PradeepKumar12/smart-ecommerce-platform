import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import AdminDataTable, { type AdminColumn } from './AdminDataTable'

interface Row {
  id: number
  name: string
}

const columns: AdminColumn<Row>[] = [
  { key: 'name', header: 'Name', render: (row) => row.name },
]

describe('AdminDataTable', () => {
  it('requests server-side pagination when moving to the next page', () => {
    const onPageChange = vi.fn()
    render(
      <AdminDataTable
        data={{ content: [{ id: 2, name: 'Page two' }], page: 1, size: 1, totalElements: 2, totalPages: 2 }}
        columns={columns}
        loading={false}
        error=""
        onRetry={vi.fn()}
        onPageChange={onPageChange}
      />,
    )

    expect(screen.getByText('Page two')).toBeInTheDocument()
    expect(screen.getByText('2 records · Page 2 of 2')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Previous' }))
    expect(onPageChange).toHaveBeenCalledWith(0)
    expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled()
  })
})
