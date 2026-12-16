import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { getErrorMessage } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/useAuth'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Input from '../../shared/components/Input'

export default function AdminLoginPage() {
  const { session, signIn, signOut } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (session?.role === 'ADMIN') return <Navigate to="/admin" replace />
  if (session) return <Navigate to="/products" replace />

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await signIn(email.trim(), password)
      if (sessionStorage.getItem('ecommerce.role') !== 'ADMIN') {
        signOut()
        setError('This account does not have administrator access.')
        return
      }
      navigate('/admin', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to sign in.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-card">
        <p className="eyebrow">NOVA ADMINISTRATION</p>
        <h1>Administrator sign in.</h1>
        <p className="muted">Admin access is provisioned by an operator.</p>
        <ErrorMessage message={error} />
        <form className="form-stack" onSubmit={handleSubmit}>
          <label>Email address<Input type="email" autoComplete="username" value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
          <label>Password<Input type="password" autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} required /></label>
          <Button className="button-primary button-wide" disabled={submitting}>
            {submitting ? 'Signing in…' : 'Sign in'}
          </Button>
        </form>
        <p className="auth-switch"><Link to="/products">Return to NOVA Market</Link></p>
      </div>
    </section>
  )
}
