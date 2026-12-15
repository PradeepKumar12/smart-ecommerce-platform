import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { addCartItem } from '../../shared/api/cart'
import { getErrorMessage } from '../../shared/api/client'
import { getProduct } from '../../shared/api/products'
import { useAuth } from '../../shared/auth/useAuth'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import { formatMoney } from '../../shared/format'
import { parseId } from '../../shared/ids'
import type { Product } from '../../shared/types'

export default function ProductDetailsPage() {
  const { id: idParam } = useParams()
  const id = parseId(idParam)
  const { session } = useAuth()
  const navigate = useNavigate()
  const [product, setProduct] = useState<Product | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    if (id === null) return
    let active = true
    getProduct(id)
      .then((result) => { if (active) setProduct(result) })
      .catch((failure: unknown) => { if (active) setError(getErrorMessage(failure, 'Product could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])

  async function addToBag() {
    if (!product) return
    if (!session) {
      navigate('/login', { state: { from: { pathname: `/products/${product.id}` } } })
      return
    }
    setBusy(true)
    setError('')
    try {
      await addCartItem(product.id, 1)
      setNotice('Added to your bag.')
    } catch (failure) {
      setError(getErrorMessage(failure, 'Could not add this product to your bag.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="page-container content-page">
      <Link className="text-link" to="/products">← Back to the collection</Link>
      {id === null ? <ErrorMessage message="Invalid product ID." /> : loading ? (
        <Loader>Loading product…</Loader>
      ) : (
        <>
          <ErrorMessage message={error} />
          {notice && <div className="notice" role="status">{notice}</div>}
          {product && (
            <div className="detail-card">
              <p className="eyebrow">THE GOOD STUFF</p>
              <h1>{product.name}</h1>
              <p>{product.description || 'Made for the little moments that matter.'}</p>
              <p className="detail-price">{formatMoney(product.price)}</p>
              <p>{product.stockQuantity > 0 ? `${product.stockQuantity} in stock` : 'Out of stock'}</p>
              <Button className="button-primary" type="button" onClick={() => void addToBag()}
                disabled={busy || product.stockQuantity < 1}>
                {busy ? 'Adding…' : 'Add to bag'}
              </Button>
            </div>
          )}
        </>
      )}
    </section>
  )
}
