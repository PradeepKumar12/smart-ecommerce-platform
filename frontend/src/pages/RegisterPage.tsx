import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { getErrorMessage } from '../api/client'
import { register } from '../api/auth'
import { useAuth } from '../auth/useAuth'

export default function RegisterPage() {
  const { session } = useAuth()
  const navigate = useNavigate()
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (session) return <Navigate to="/products" replace />

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      const user = await register({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
        password,
      })
      navigate('/login', { replace: true, state: { registeredEmail: user.email } })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to create your account. Please try again.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-card">
        <div className="auth-mark" aria-hidden="true">N</div>
        <p className="eyebrow">A BETTER KIND OF EVERYDAY</p>
        <h1>Make room for good things.</h1>
        <p className="muted">Create an account and find your new favorites.</p>

        {error && <div className="notice error-notice" role="alert">{error}</div>}

        <form className="form-stack" onSubmit={handleSubmit}>
          <div className="form-row">
            <label>
              First name
              <input
                autoComplete="given-name"
                value={firstName}
                onChange={(event) => setFirstName(event.target.value)}
                maxLength={50}
                required
              />
            </label>
            <label>
              Last name
              <input
                autoComplete="family-name"
                value={lastName}
                onChange={(event) => setLastName(event.target.value)}
                maxLength={50}
                required
              />
            </label>
          </div>
          <label>
            Email address
            <input
              autoComplete="email"
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              maxLength={150}
              placeholder="you@example.com"
              required
            />
          </label>
          <label>
            Password
            <input
              autoComplete="new-password"
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              minLength={8}
              maxLength={72}
              aria-describedby="password-requirements"
              required
            />
          </label>
          <small id="password-requirements">
            8 to 72 characters, including an uppercase letter, a lowercase letter, a number, and a symbol.
          </small>
          <button className="button button-primary button-wide" disabled={submitting}>
            {submitting ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="auth-switch">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </section>
  )
}
