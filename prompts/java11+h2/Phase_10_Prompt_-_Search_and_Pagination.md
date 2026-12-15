# PHASE-10: SEARCH AND PAGINATION

Enhance Product Module. Keep the existing GET /api/products contract working (defaults apply when no params are sent).

Implement:

- Search By Name (case-insensitive contains)
- Search By Price Range (minPrice, maxPrice; reject min > max with 400)
- Pagination (page, size; default size 10, max size 100)
- Sorting (sort=field,direction; whitelist: name, price, createdAt; reject others with 400)

Response must include: content, page, size, totalElements, totalPages.

Rules:

- Use Spring Data Pageable / Specifications or derived queries. No string-concatenated SQL.
- Add a Flyway migration with indexes that support name and price search.
- Prices use BigDecimal.

Add:

- API Tests (filters, combined filters, empty result, invalid params)
- Repository Tests (@DataJpaTest)
- SQL practice queries

Update documentation.

Stop after Search Module.
