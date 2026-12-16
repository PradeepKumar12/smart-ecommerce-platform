import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Loader from '../../shared/components/Loader'
import {
  createSellerProduct,
  deleteSellerProduct,
  getSellerProducts,
  updateSellerProduct,
  type SellerProduct,
  type SellerProductRequest,
} from '../api/sellerApi'
import ProductForm from '../components/ProductForm'

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })

export default function SellerProductsPage() {
  const [products, setProducts] = useState<SellerProduct[]>([])
  const [editing, setEditing] = useState<SellerProduct | 'new' | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    getSellerProducts()
      .then((productData) => {
        if (active) setProducts(productData)
      })
      .catch((requestError) => {
        if (active) setError(getErrorMessage(requestError, 'Unable to load products.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  async function save(request: SellerProductRequest) {
    if (editing !== null && editing !== 'new') {
      const updated = await updateSellerProduct(editing.id, request)
      setProducts((current) => current.map((item) => item.id === updated.id ? updated : item))
    } else {
      const created = await createSellerProduct(request)
      setProducts((current) => [...current, created])
    }
    setEditing(null)
  }

  async function remove(product: SellerProduct) {
    setError('')
    try {
      await deleteSellerProduct(product.id)
      setProducts((current) => current.filter((item) => item.id !== product.id))
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to delete product.'))
    }
  }

  if (loading) return <Loader>Loading products…</Loader>
  return (
    <div className="seller-page">
      <div className="seller-page-heading">
        <div><p className="eyebrow">CATALOG</p><h1>My products</h1></div>
        <Button className="button-primary" onClick={() => setEditing('new')}>Add product</Button>
      </div>
      <ErrorMessage message={error} />
      {editing && (
        <section className="seller-panel">
          <h2>{editing === 'new' ? 'Add product' : 'Edit product'}</h2>
          <ProductForm
            product={editing === 'new' ? undefined : editing}
            onSubmit={save}
            onCancel={() => setEditing(null)}
          />
        </section>
      )}
      {products.length === 0 ? (
        <p className="seller-empty">No products yet.</p>
      ) : (
        <div className="seller-table-wrap">
          <table className="seller-table">
            <thead><tr><th>Product</th><th>Price</th><th>Stock</th><th>Actions</th></tr></thead>
            <tbody>
              {products.map((product) => (
                <tr key={product.id}>
                  <td>{product.name}</td>
                  <td>{money.format(product.price)}</td>
                  <td>{product.stockQuantity}</td>
                  <td>
                    <button type="button" className="seller-link-button" onClick={() => setEditing(product)}>Edit</button>
                    <button type="button" className="seller-link-button seller-link-danger" onClick={() => void remove(product)}>Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
