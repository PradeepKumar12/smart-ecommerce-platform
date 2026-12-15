# PHASE-19: PERFORMANCE OPTIMIZATION

Measure first, optimize second. Record before and after numbers in docs/performance-report.md.

Review and improve:

- Database query optimization (check generated SQL, add indexes via Flyway)
- N+1 query prevention (fetch joins or entity graphs; assert query counts in tests)
- Pagination and sorting on all list endpoints
- Search optimization
- Transaction scope (keep transactions short, read-only where possible)
- API response size (DTO projections)
- Frontend lazy loading (React.lazy per role area)
- React rendering optimization (memoization only where measured)

Add:

- Query count tests
- A simple repeatable load check using a free tool (for example a small script or JMeter/k6 if installed). Do not install without permission.

Do not change API contracts.

Stop after Performance Optimization.
