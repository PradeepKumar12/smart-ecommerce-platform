import { useEffect, useState } from 'react'
import { getErrorMessage } from '../../shared/api/client'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Input from '../../shared/components/Input'
import Loader from '../../shared/components/Loader'
import {
  getLowStock,
  getSellerProducts,
  updateSellerStock,
  type SellerProduct,
} from '../api/sellerApi'
import LowStockList from '../components/LowStockList'

export default function SellerInventoryPage() {
  const [products, setProducts] = useState<SellerProduct[]>([])
  const [lowStock, setLowStock] = useState<SellerProduct[]>([])
  const [threshold, setThreshold] = useState('10')
  const [stockDrafts, setStockDrafts] = useState<Record<number, string>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  async function load() {
    setLoading(true)
    setError('')
    try {
      const parsedThreshold = Number(threshold)
      if (!Number.isInteger(parsedThreshold) || parsedThreshold < 0) {
        setError('Threshold must be zero or greater.')
        setLoading(false)
        return
      }
      const [productData, lowStockData] = await Promise.all([
        getSellerProducts(),
        getLowStock(parsedThreshold),
      ])
      setProducts(productData)
      setLowStock(lowStockData)
      setStockDrafts(Object.fromEntries(
        productData.map((product) => [product.id, String(product.stockQuantity)]),
      ))
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load inventory.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let active = true
    Promise.all([getSellerProducts(), getLowStock(10)])
      .then(([productData, lowStockData]) => {
        if (!active) return
        setProducts(productData)
        setLowStock(lowStockData)
        setStockDrafts(Object.fromEntries(
          productData.map((product) => [product.id, String(product.stockQuantity)]),
        ))
        setLoading(false)
      })
      .catch((requestError) => {
        if (!active) return
        setError(getErrorMessage(requestError, 'Unable to load inventory.'))
        setLoading(false)
      })
    return () => { active = false }
  }, [])

  async function saveStock(productId: number) {
    setError('')
    const stockQuantity = Number(stockDrafts[productId])
    if (!Number.isInteger(stockQuantity) || stockQuantity < 0) {
      setError('Stock quantity must be a whole number zero or greater.')
      return
    }
    try {
      const updated = await updateSellerStock(productId, stockQuantity)
      setProducts((current) => current.map((item) => item.id === updated.id ? updated : item))
      await load()
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to update stock.'))
    }
  }

  if (loading) return <Loader>Loading inventory…</Loader>
  return (
    <div className="seller-page">
      <div className="seller-page-heading">
        <div><p className="eyebrow">WAREHOUSE</p><h1>Inventory</h1></div>
        <div className="seller-inline-filter">
          <label>Low-stock threshold
            <Input type="number" min="0" step="1" value={threshold} onChange={(event) => setThreshold(event.target.value)} />
          </label>
          <Button type="button" className="button-outline" onClick={() => void load()}>Apply</Button>
        </div>
      </div>
      <ErrorMessage message={error} />
      <section className="seller-panel">
        <h2>Low stock alerts</h2>
        <LowStockList products={lowStock} />
      </section>
      {products.length === 0 ? (
        <p className="seller-empty">No inventory items.</p>
      ) : (
        <div className="seller-table-wrap">
          <table className="seller-table">
            <thead><tr><th>Product</th><th>Available</th><th>Update stock</th></tr></thead>
            <tbody>
              {products.map((product) => (
                <tr key={product.id}>
                  <td>{product.name}</td>
                  <td>{product.stockQuantity}</td>
                  <td>
                    <div className="seller-stock-action">
                      <Input
                        type="number"
                        min="0"
                        step="1"
                        value={stockDrafts[product.id] ?? String(product.stockQuantity)}
                        onChange={(event) => setStockDrafts((current) => ({
                          ...current,
                          [product.id]: event.target.value,
                        }))}
                      />
                      <Button type="button" className="button-outline button-small" onClick={() => void saveStock(product.id)}>Update</Button>
                    </div>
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
