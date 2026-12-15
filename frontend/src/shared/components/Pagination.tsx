import Button from './Button'

export default function Pagination({ page, totalPages, first, last, onPageChange }: {
  page: number
  totalPages: number
  first: boolean
  last: boolean
  onPageChange: (page: number) => void
}) {
  return (
    <div className="pagination">
      <span>Page {page + 1} of {Math.max(totalPages, 1)}</span>
      <div className="pagination-actions">
        <Button className="button-outline" type="button" disabled={first} onClick={() => onPageChange(page - 1)}>
          Previous
        </Button>
        <Button className="button-outline" type="button" disabled={last} onClick={() => onPageChange(page + 1)}>
          Next
        </Button>
      </div>
    </div>
  )
}
