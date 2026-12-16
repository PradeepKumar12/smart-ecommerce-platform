import { useState, type FormEvent } from 'react'
import Button from '../../shared/components/Button'
import ErrorMessage from '../../shared/components/ErrorMessage'
import Input from '../../shared/components/Input'
import type { SellerProduct, SellerProductRequest } from '../api/sellerApi'

export default function ProductForm({
  product,
  onSubmit,
  onCancel,
}: {
  product?: SellerProduct
  onSubmit: (request: SellerProductRequest) => Promise<void>
  onCancel: () => void
}) {
  const [name, setName] = useState(product?.name ?? '')
  const [description, setDescription] = useState(product?.description ?? '')
  const [price, setPrice] = useState(product ? String(product.price) : '')
  const [stockQuantity, setStockQuantity] = useState(
    product ? String(product.stockQuantity) : '0',
  )
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    if (name.trim().length < 2 || name.trim().length > 150) {
      setError('Product name must contain between 2 and 150 characters.')
      return
    }
    if (description.length > 1000) {
      setError('Description must not exceed 1000 characters.')
      return
    }
    const parsedPrice = Number(price)
    const parsedStock = Number(stockQuantity)
    if (!Number.isFinite(parsedPrice) || parsedPrice <= 0) {
      setError('Price must be greater than zero.')
      return
    }
    if (!Number.isInteger(parsedStock) || parsedStock < 0) {
      setError('Stock quantity must be a whole number zero or greater.')
      return
    }

    setSubmitting(true)
    try {
      await onSubmit({
        name: name.trim(),
        description: description.trim() || undefined,
        price: parsedPrice,
        stockQuantity: parsedStock,
      })
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Unable to save product.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form className="seller-form" onSubmit={submit} noValidate>
      <ErrorMessage message={error} />
      <label>
        Product name
        <Input value={name} onChange={(event) => setName(event.target.value)} required />
      </label>
      <label>
        Description
        <textarea
          className="seller-textarea"
          value={description}
          onChange={(event) => setDescription(event.target.value)}
          maxLength={1000}
        />
      </label>
      <div className="seller-form-grid">
        <label>
          Price
          <Input
            type="number"
            min="0.01"
            step="0.01"
            value={price}
            onChange={(event) => setPrice(event.target.value)}
            required
          />
        </label>
        <label>
          Stock quantity
          <Input
            type="number"
            min="0"
            step="1"
            value={stockQuantity}
            onChange={(event) => setStockQuantity(event.target.value)}
            required
          />
        </label>
      </div>
      <div className="seller-form-actions">
        <Button type="button" className="button-outline" onClick={onCancel}>Cancel</Button>
        <Button className="button-primary" disabled={submitting}>
          {submitting ? 'Saving…' : product ? 'Save changes' : 'Add product'}
        </Button>
      </div>
    </form>
  )
}
