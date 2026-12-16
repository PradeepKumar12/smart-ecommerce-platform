export default function SummaryCard({
  label,
  value,
  detail,
}: {
  label: string
  value: string
  detail?: string
}) {
  return (
    <article className="seller-summary-card">
      <p className="seller-summary-label">{label}</p>
      <strong className="seller-summary-value">{value}</strong>
      {detail && <span className="seller-summary-detail">{detail}</span>}
    </article>
  )
}
