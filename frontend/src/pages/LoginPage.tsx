import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { useAuth } from '../auth/useAuth'

interface LoginLocationState {
  from?: { pathname?: string }
  registeredEmail?: string
}

export default function LoginPage() {
  const { session, signIn } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const state = location.state as LoginLocationState | null
  const [email, setEmail] = useState(state?.registeredEmail ?? '')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (session) return <Navigate to="/products" replace />

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await signIn(email.trim(), password)
      navigate(state?.from?.pathname || '/products', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to sign in. Please try again.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-card">
        <div className="auth-mark" aria-hidden="true">N</div>
        <p className="eyebrow">WELCOME BACK</p>
        <h1>Good things, right this way.</h1>
        <p className="muted">Sign in to pick up where you left off.</p>

        {state?.registeredEmail && (
          <div className="notice success-notice" role="status">
            Account created. Sign in with {state.registeredEmail}.
          </div>
        )}
        {error && <div className="notice error-notice" role="alert">{error}</div>}

        <form className="form-stack" onSubmit={handleSubmit}>
          <label>
            Email address
            <input
              autoComplete="email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="you@example.com"
              required
            />
          </label>
          <label>
            Password
            <input
              autoComplete="current-password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="Your password"
              required
            />
          </label>
          <button className="button button-primary button-wide" disabled={submitting}>
            {submitting ? 'Signing in…' : 'Sign in'}
          </button>
        </form>

        <p className="auth-switch">
          New around here? <Link to="/register">Create an account</Link>
        </p>
      </div>
    </section>
  )
}
