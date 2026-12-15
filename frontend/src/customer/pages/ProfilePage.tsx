import { useAuth } from '../../shared/auth/useAuth'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'

export default function ProfilePage() {
  const { currentUser, userLoading, userError, refreshUser } = useAuth()

  return (
    <section className="page-container content-page">
      <p className="eyebrow">YOUR ACCOUNT</p>
      <h1>Profile<span className="title-period">.</span></h1>
      {userLoading ? <Loader>Loading your profile…</Loader> : userError ? (
        <>
          <ErrorMessage message={userError} />
          <Button className="button-outline" type="button" onClick={() => void refreshUser()}>Try again</Button>
        </>
      ) : currentUser ? (
        <div className="detail-card">
          <p><strong>Name:</strong> {currentUser.firstName} {currentUser.lastName}</p>
          <p><strong>Email:</strong> {currentUser.email}</p>
          <p><strong>Role:</strong> {currentUser.role}</p>
        </div>
      ) : <p>No profile available.</p>}
    </section>
  )
}
