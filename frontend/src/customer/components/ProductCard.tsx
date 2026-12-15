import { Link } from 'react-router-dom'
import Button from '../../shared/components/Button'
import { formatMoney } from '../../shared/format'
import type { Product } from '../../shared/types'

export default function ProductCard({ product, index, onAdd, adding }: {
  product: Product
  index: number
  onAdd: (product: Product) => void
  adding: boolean
}) {
  return (
    <article className="product-card">
      <div className={`product-art product-art-${index % 4}`} aria-hidden="true">
        <span className="art-orbit" />
        <span className="art-spark">✳</span>
        <span className="art-initial">{product.name.slice(0, 1).toUpperCase()}</span>
      </div>
      <div className="product-card-body">
        <div className="product-card-heading">
          <h3><Link to={`/products/${product.id}`}>{product.name}</Link></h3>
          <span className="product-price">{formatMoney(product.price)}</span>
        </div>
        <p className="product-description">{product.description || 'Made for the little moments that matter.'}</p>
        <div className="product-card-bottom">
          <span className={product.stockQuantity > 0 ? 'stock-label' : 'stock-label out-of-stock'}>
            {product.stockQuantity > 0 ? `${product.stockQuantity} in stock` : 'Out of stock'}
          </span>
          <Button
            className="button-small button-dark"
            type="button"
            onClick={() => onAdd(product)}
            disabled={product.stockQuantity < 1 || adding}
          >
            {adding ? 'Adding…' : 'Add to bag'}
          </Button>
        </div>
      </div>
    </article>
  )
}
