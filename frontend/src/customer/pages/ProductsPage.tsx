import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { addCartItem } from '../../shared/api/cart'
import { getErrorMessage } from '../../shared/api/client'
import { searchProducts } from '../../shared/api/products'
import { useAuth } from '../../shared/auth/useAuth'
import Pagination from '../../shared/components/Pagination'
import type { Product, ProductSearchParams, ProductSearchResponse } from '../../shared/types'
import ProductCard from '../components/ProductCard'

const initialQuery: ProductSearchParams = {
  page: 0,
  size: 8,
  sortBy: 'createdAt',
  sortDirection: 'desc',
}

export default function ProductsPage() {
  const { session } = useAuth()
  const navigate = useNavigate()
  const [query, setQuery] = useState<ProductSearchParams>(initialQuery)
  const [results, setResults] = useState<ProductSearchResponse | null>(null)
  const [searchText, setSearchText] = useState('')
  const [minPrice, setMinPrice] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [sort, setSort] = useState('createdAt:desc')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [addingProduct, setAddingProduct] = useState<number | null>(null)

  useEffect(() => {
    let active = true
    searchProducts(query)
      .then((response) => {
        if (active) setResults(response)
      })
      .catch((requestError: unknown) => {
        if (active) setError(getErrorMessage(requestError, 'Products could not be loaded.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [query])

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setLoading(true)
    setError('')
    setNotice('')
    const [sortBy, sortDirection] = sort.split(':') as [
      ProductSearchParams['sortBy'],
      ProductSearchParams['sortDirection'],
    ]
    setQuery({
      ...initialQuery,
      name: searchText.trim() || undefined,
      minPrice: minPrice ? Number(minPrice) : undefined,
      maxPrice: maxPrice ? Number(maxPrice) : undefined,
      sortBy,
      sortDirection,
    })
  }

  function clearSearch() {
    setLoading(true)
    setError('')
    setNotice('')
    setSearchText('')
    setMinPrice('')
    setMaxPrice('')
    setSort('createdAt:desc')
    setQuery({ ...initialQuery })
  }

  function changePage(page: number) {
    setLoading(true)
    setError('')
    setQuery((current) => ({ ...current, page }))
  }

  async function handleAdd(product: Product) {
    if (!session) {
      navigate('/login', { state: { from: { pathname: '/products' } } })
      return
    }

    setNotice('')
    setAddingProduct(product.id)
    try {
      await addCartItem(product.id, 1)
      setNotice(`${product.name} added to your bag.`)
    } catch (requestError) {
      setNotice(getErrorMessage(requestError, 'Could not add this product to your bag.'))
    } finally {
      setAddingProduct(null)
    }
  }

  const totalPages = results?.totalPages ?? 0

  return (
    <div className="store-page">
      <section className="store-hero">
        <div className="store-hero-copy">
          <p className="eyebrow">THOUGHTFULLY PICKED, MADE TO LAST</p>
          <h1>Find your next<br /><span>favorite thing.</span></h1>
          <p className="hero-subtitle">A little more joy in the everyday. Discover pieces made to feel right at home.</p>
          <a className="button button-primary hero-link" href="#catalog">Explore the collection <span aria-hidden="true">↘</span></a>
        </div>
        <div className="hero-still-life" aria-hidden="true">
          <div className="hero-sun" />
          <div className="hero-vase" />
          <div className="hero-book hero-book-one" />
          <div className="hero-book hero-book-two" />
          <span className="hero-still-label">GOOD THINGS<br />LIVE HERE</span>
        </div>
        <div className="hero-note">01 — CURATED FOR YOUR SPACE</div>
      </section>

      <section className="catalog-section" id="catalog">
        <div className="section-heading">
          <div>
            <p className="eyebrow">THE GOOD STUFF</p>
            <h2>A collection to come back to</h2>
          </div>
          {results && <span className="result-count">{results.totalElements} items</span>}
        </div>

        <form className="filter-bar" onSubmit={handleSearch}>
          <label className="filter-search">
            <span className="sr-only">Search products</span>
            <span className="search-icon" aria-hidden="true">⌕</span>
            <input
              aria-label="Search products"
              value={searchText}
              onChange={(event) => setSearchText(event.target.value)}
              placeholder="Search the collection"
            />
          </label>
          <label>
            <span className="sr-only">Minimum price</span>
            <input
              aria-label="Minimum price"
              type="number"
              min="0"
              step="0.01"
              value={minPrice}
              onChange={(event) => setMinPrice(event.target.value)}
              placeholder="Min price"
            />
          </label>
          <label>
            <span className="sr-only">Maximum price</span>
            <input
              aria-label="Maximum price"
              type="number"
              min="0"
              step="0.01"
              value={maxPrice}
              onChange={(event) => setMaxPrice(event.target.value)}
              placeholder="Max price"
            />
          </label>
          <label>
            <span className="sr-only">Sort products</span>
            <select aria-label="Sort products" value={sort} onChange={(event) => setSort(event.target.value)}>
              <option value="createdAt:desc">Newest first</option>
              <option value="name:asc">Name A–Z</option>
              <option value="name:desc">Name Z–A</option>
              <option value="price:asc">Price low to high</option>
              <option value="price:desc">Price high to low</option>
            </select>
          </label>
          <button className="button button-dark filter-submit">Search</button>
          <button className="button button-quiet" type="button" onClick={clearSearch}>Reset</button>
        </form>

        {notice && <div className="notice" role="status">{notice}</div>}
        {error && <div className="notice error-notice" role="alert">{error}</div>}
        {loading ? (
          <div className="loading-state" role="status">Finding the good stuff…</div>
        ) : results?.content.length ? (
          <>
            <div className="product-grid">
              {results.content.map((product, index) => (
                <ProductCard
                  key={product.id}
                  product={product}
                  index={index}
                  onAdd={handleAdd}
                  adding={addingProduct === product.id}
                />
              ))}
            </div>
            <Pagination page={results.page} totalPages={totalPages} first={results.first}
              last={results.last} onPageChange={changePage} />
          </>
        ) : !error ? (
          <div className="empty-state">
            <span className="empty-spark" aria-hidden="true">✳</span>
            <h3>No pieces found just yet.</h3>
            <p>Try a different search or clear your filters.</p>
            <button className="button button-outline" type="button" onClick={clearSearch}>Clear filters</button>
          </div>
        ) : null}
      </section>
    </div>
  )
}
