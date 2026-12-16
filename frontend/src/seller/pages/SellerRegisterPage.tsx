import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { getErrorMessage } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/useAuth'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Input from '../../shared/components/Input'
import { registerSeller } from '../api/sellerApi'

export default function SellerRegisterPage() {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [storeName, setStoreName] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      await registerSeller({ firstName, lastName, email: email.trim(), password, storeName })
      await signIn(email.trim(), password)
      navigate('/seller', { replace: true })
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to register seller.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-card">
        <p className="eyebrow">SELLER REGISTRATION</p>
        <h1>Open your store.</h1>
        <ErrorMessage message={error} />
        <form className="form-stack" onSubmit={handleSubmit}>
          <div className="seller-form-grid">
            <label>First name<Input value={firstName} onChange={(event) => setFirstName(event.target.value)} required /></label>
            <label>Last name<Input value={lastName} onChange={(event) => setLastName(event.target.value)} required /></label>
          </div>
          <label>Store name<Input value={storeName} onChange={(event) => setStoreName(event.target.value)} required /></label>
          <label>Email address<Input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required /></label>
          <label>Password<Input type="password" value={password} onChange={(event) => setPassword(event.target.value)} required /></label>
          <Button className="button-primary button-wide" disabled={submitting}>
            {submitting ? 'Creating…' : 'Create seller account'}
          </Button>
        </form>
        <p className="auth-switch">Already a seller? <Link to="/seller/login">Sign in</Link></p>
      </div>
    </section>
  )
}
