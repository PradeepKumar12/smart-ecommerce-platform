import { useEffect } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'

export default function SessionExpiryRedirect() {
  const navigate = useNavigate()
  const location = useLocation()

  useEffect(() => {
    function redirect() {
      navigate('/login', { replace: true, state: { from: location } })
    }
    window.addEventListener('ecommerce:session-expired', redirect)
    return () => window.removeEventListener('ecommerce:session-expired', redirect)
  }, [location, navigate])

  return null
}
