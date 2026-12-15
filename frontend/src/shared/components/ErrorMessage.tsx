export default function ErrorMessage({ message }: { message: string }) {
  return message ? <div className="notice error-notice" role="alert">{message}</div> : null
}
