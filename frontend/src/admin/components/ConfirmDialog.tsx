import Button from '../../shared/components/Button'

export default function ConfirmDialog({
  title,
  message,
  confirmLabel = 'Confirm',
  busy = false,
  onConfirm,
  onCancel,
}: {
  title: string
  message: string
  confirmLabel?: string
  busy?: boolean
  onConfirm: () => void
  onCancel: () => void
}) {
  return (
    <div className="admin-dialog-backdrop">
      <section
        className="admin-confirm-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="admin-dialog-title"
        aria-describedby="admin-dialog-message"
      >
        <h2 id="admin-dialog-title">{title}</h2>
        <p id="admin-dialog-message">{message}</p>
        <div className="admin-dialog-actions">
          <Button type="button" className="button-outline" disabled={busy} onClick={onCancel}>
            Cancel
          </Button>
          <Button type="button" className="button-primary" disabled={busy} onClick={onConfirm}>
            {busy ? 'Please wait…' : confirmLabel}
          </Button>
        </div>
      </section>
    </div>
  )
}
