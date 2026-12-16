import type { SellerProduct } from '../api/sellerApi'

export default function LowStockList({ products }: { products: SellerProduct[] }) {
  if (products.length === 0) {
    return <p className="seller-empty">No low-stock products.</p>
  }

  return (
    <ul className="seller-low-stock-list">
      {products.map((product) => (
        <li key={product.id}>
          <span>{product.name}</span>
          <strong>{product.stockQuantity} left</strong>
        </li>
      ))}
    </ul>
  )
}
