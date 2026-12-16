# Phase 19 Performance Report

## Summary

Performance was measured before making changes. Seller sales and earnings, the admin platform-sales report, the public product listing, and frontend route loading were then optimized without changing API response contracts.

## Measurements

### Database query counts

`PerformanceQueryCountTest` seeds five paid seller orders, one paid-but-cancelled order, one unpaid order, and a refund. It uses Hibernate statistics after fixture setup to count SQL statements issued by each service call; the cancelled and unpaid fixtures must not inflate sales.

| Operation | Before | After | Notes |
|---|---:|---:|---|
| Seller sales, 5 paid orders | 7 | 2 | Before: seller lookup, seller-order fetch, and one payment-existence query per order. After: seller lookup and one grouped sales projection query. |
| Seller earnings, 5 paid orders and 1 refund | Not separately captured | 3 | Seller lookup, grouped sales query, and grouped refund-allocation query. |
| Admin platform sales, same fixture | Not separately captured | 2 | One grouped successful-sales query and one grouped refund-allocation query. |

The seller-sales query count fell by 5 statements (71.4%) for the five reportable-order fixture. The optimized count stays independent of the number of matching orders. The test also verifies quantity, gross sales, refund allocation, and net revenue: 15 units, $150.00 gross, $5.00 refunded, and $145.00 net.

### Frontend production JavaScript

| Metric | Before | After | Change |
|---|---:|---:|---:|
| Entry JavaScript | 391.86 kB | 333.17 kB | -58.69 kB (-15.0%) |
| Entry JavaScript gzip | 118.27 kB | 107.55 kB | -10.72 kB (-9.1%) |
| CSS | 28.34 kB | 28.34 kB | No change |

Customer, seller, and admin pages are now loaded through route-level dynamic imports. The build emits page chunks so users do not download all role pages with the initial route.

## Changes

- Replaced seller and admin per-order payment checks and lazy order-item reads with grouped JPA projections.
- Aggregated refund allocations in the database, preserving idempotency-key de-duplication, mixed-seller allocation, and `BigDecimal` rounding.
- Added Hibernate-statistics integration tests for seller sales, seller earnings, and admin platform sales.
- Added Flyway V14 indexes for seller/order-item joins and payment success/refund lookups.
- Changed the public product listing to retrieve active products in ID order directly from the database, rather than loading inactive products and filtering them in Java.
- Lazy-loaded page modules in the frontend and added a loading status while a route chunk is fetched.
- Added a repeatable PowerShell HTTP timing check at `scripts/performance-check.ps1`.

## Validation and limitations

- The targeted performance integration test passed: 3 tests, 0 failures.
- Full backend verification passed: 143 tests, 0 failures, 0 errors, 0 skipped. Maven printed repository metadata TLS trust warnings, but all dependencies resolved and verification completed successfully.
- Frontend tests passed: 34 tests across 19 files.
- Frontend production build and lint passed.
- The frontend main entry decreased as shown above; the emitted page chunks are loaded on demand.
- No HTTP load run was recorded: no backend process was listening on port 8080, and the earlier paused Phase 16 startup was not retried. The script can be run against a locally started backend:

  ```powershell
  .\scripts\performance-check.ps1 -Requests 100
  ```

- `k6` and JMeter are not installed; no tool was installed.
- Existing legacy array endpoints remain unpaginated because changing their response shape would violate the no-contract-change requirement. Product search and admin list endpoints retain their existing pagination and sorting behavior.
- H2/MySQL compatibility does not prove that the migration or aggregate queries run on MySQL; a MySQL validation environment is not configured.
- The seller/admin aggregate queries still scan matching historical sales to produce all-time daily and monthly report buckets. Date-bounded reporting and database-specific execution-plan analysis remain future work.
