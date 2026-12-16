import type { ReactNode } from 'react'
import Button from '../../shared/components/Button'
import Loader from '../../shared/components/Loader'
import type { AdminPage } from '../api/adminApi'

export interface AdminColumn<T> {
  key: string
  header: string
  render: (row: T) => ReactNode
}

export default function AdminDataTable<T>({
  data,
  columns,
  loading,
  error,
  onRetry,
  onPageChange,
}: {
  data: AdminPage<T> | null
  columns: AdminColumn<T>[]
  loading: boolean
  error: string
  onRetry: () => void
  onPageChange: (page: number) => void
}) {
  if (loading) return <Loader>Loading records…</Loader>
  if (error) {
    return (
      <div className="admin-table-state">
        <p role="alert">{error}</p>
        <Button type="button" className="button-outline" onClick={onRetry}>Try again</Button>
      </div>
    )
  }
  if (!data || data.content.length === 0) {
    return <p className="admin-empty">No records found.</p>
  }

  const totalPages = Math.max(data.totalPages, 1)
  return (
    <>
      <div className="admin-table-wrap">
        <table className="admin-table">
          <thead>
            <tr>{columns.map((column) => <th key={column.key}>{column.header}</th>)}</tr>
          </thead>
          <tbody>
            {data.content.map((row, index) => (
              <tr key={getRowKey(row, index)}>
                {columns.map((column) => <td key={column.key}>{column.render(row)}</td>)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <nav className="admin-pagination" aria-label="Table pagination">
        <span>
          {data.totalElements} records · Page {data.page + 1} of {totalPages}
        </span>
        <div>
          <Button
            type="button"
            className="button-outline button-small"
            disabled={data.page <= 0}
            onClick={() => onPageChange(data.page - 1)}
          >
            Previous
          </Button>
          <Button
            type="button"
            className="button-outline button-small"
            disabled={data.page + 1 >= totalPages}
            onClick={() => onPageChange(data.page + 1)}
          >
            Next
          </Button>
        </div>
      </nav>
    </>
  )
}

function getRowKey<T>(row: T, index: number): string | number {
  if (typeof row === 'object' && row !== null && 'id' in row) {
    return String(row.id)
  }
  if (typeof row === 'object' && row !== null && 'userId' in row) {
    return String(row.userId)
  }
  return index
}
