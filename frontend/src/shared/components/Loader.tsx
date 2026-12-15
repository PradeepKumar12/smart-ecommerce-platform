export default function Loader({ children }: { children: string }) {
  return <div className="loading-state" role="status">{children}</div>
}
