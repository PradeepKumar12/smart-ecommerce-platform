# Production Readiness Interview Notes

1. **Why use a common success envelope but leave errors and 204 responses distinct?**
   The envelope gives successful JSON responses a stable metadata/data shape. Errors already have a useful established schema, while `204 No Content` semantically means there is no response body to wrap.

2. **How does the backend avoid exposing user data across accounts?**
   The authenticated principal is used for user lookup and ownership-scoped cart, order, and payment queries. User enumeration and product writes require the `ADMIN` role; public registration always creates a customer.

3. **How are schema changes and JPA mappings kept consistent?**
   Flyway migrations create and evolve the schema; Hibernate runs with `ddl-auto: validate`, so it checks mappings without becoming the schema-change mechanism.

4. **What does the production profile guarantee, and what remains?**
   It requires database and JWT configuration, disables the H2 console and Swagger, and avoids a built-in JWT fallback. A production JDBC driver, deployment secrets, TLS, backups, monitoring, rate limits, and operational admin provisioning still need to be supplied.

5. **How were lazy-loading query patterns addressed?**
   Entity graphs fetch cart items/products and order items along with their parent records, avoiding repeated lazy queries during response mapping. Flyway also adds indexes for order history, order-item lookup, and price filtering.

6. **Why check a JWT role against the persisted user role?**
   A valid signature alone does not reflect later role changes. Comparing the claim to the current account role rejects stale tokens instead of preserving outdated privileges.

7. **Does H2 MySQL mode guarantee migration compatibility with MySQL?**
   No. MySQL must be tested separately, especially when existing migrations contain H2-specific identity syntax.

8. **Why widen order-item product names when expanding product names?**
   Order items retain a purchase-time name snapshot, which must be able to store every valid product name.

9. **Why apply a new password rule to registration rather than login?**
   Applying it to login would prevent existing users with older passwords from authenticating.

10. **Why does a cart stock check not guarantee checkout availability?**
    It does not reserve stock; another checkout can consume that inventory before this customer checks out.

11. **How are cart item operations scoped to an owner?**
    The service loads the cart for the authenticated principal and searches only that cart's items, returning `404` when an item is not present there.

12. **Why snapshot product details in an order item?**
    Later catalog updates must not rewrite the product name or price agreed at checkout.

13. **Why lock an order before cancelling it?**
    Concurrent requests must not both observe a cancellable status and restore the same stock twice.

14. **How does a conditional stock update prevent overselling?**
    The database updates a row only when its current stock is sufficient, making the check and deduction atomic.

15. **Why keep inventory movements in the same transaction as stock changes?**
    A rollback must remove both the stock update and its audit entry.

16. **How do payment requests remain idempotent under concurrency?**
    The order row is locked before checking the order-scoped key, and a database uniqueness constraint protects the same pair.

17. **Why store refunds separately from successful payment attempts?**
    It preserves the original response and amount for replay and audit; net revenue must subtract refunds.

18. **Why handle notifications after transaction commit?**
    A rolled-back payment must not trigger a successful notification; an outbox is needed for durable delivery.

19. **Why does an after-commit notification write use a new transaction?**
    The original transaction has already committed, so the notification needs its own commit boundary.

20. **What happens when notification persistence fails?**
    The failure is logged, but the committed order or payment is not rolled back; the notification is not retried.

21. **Why escape `%` and `_` in a product name search?**
    SQL LIKE treats them as wildcards, but this API promises a literal substring.

22. **Why might a name index not speed up a contains search?**
    A leading wildcard prevents a conventional B-tree from seeking directly to a name prefix.

23. **Why retain a payment idempotency key after a timeout?**
    The server may have committed the payment even though the response was lost. Replaying the same operation with the same key returns the recorded result.

24. **Why are protected frontend routes not an authorization boundary?**
    Users can call the API directly; the backend must authenticate requests and enforce roles and resource ownership.

25. **How do seller APIs prevent cross-seller access?**
     Seller identity comes from the authenticated JWT principal, and product/order queries include that seller ID. Missing or unowned rows return `404`.

26. **How are seller refunds and duplicate payment events handled?**
     Gross sales require a successful payment and a non-cancelled order. Refund rows are de-duplicated by idempotency key and subtracted once; mixed-seller refunds are allocated by item subtotal share.

27. **How is the first administrator provisioned safely?**
     A startup runner reads `ADMIN_EMAIL` and `ADMIN_PASSWORD`, creates one admin only when none exists, and otherwise skips. Public registration cannot assign the admin role.

28. **How are disabled accounts blocked after issuance of a JWT?**
     Authentication rejects disabled users, and the JWT filter verifies the persisted enabled flag and role before installing security context.

29. **Why does the admin dashboard use server-side pagination?**
     The backend owns the complete dataset and returns page metadata. Fetching and filtering one page in the browser would produce incomplete totals and could hide matching records on other pages.

30. **Why is the admin route guard not sufficient to protect management APIs?**
     Frontend code can be bypassed or API requests can be issued independently. Authorization must be enforced by Spring Security and service-level checks on every backend operation.

31. **How does the dashboard avoid duplicate refund requests?**
     It confirms the operation and sends an idempotency key to the backend refund service. The same key must be reused if the request outcome is uncertain; backend idempotency remains the source of truth.

32. **Why should coverage percentages be reviewed by module as well as in aggregate?**
     A high-level percentage can hide entire untested areas. Per-module coverage shows where workflows or pages have no tests, while branch coverage reveals decision paths not exercised by line coverage alone.

33. **Why should SpotBugs or PMD findings be reviewed rather than suppressed wholesale?**
     Static analyzers identify suspicious patterns, but frameworks such as Spring and JPA intentionally use constructor injection and mutable relationships. Each finding needs context-sensitive validation; suppressions should be narrow and justified.

34. **Why pin the JWT algorithm if signature verification is already enabled?**
     Signature verification proves the token was signed by a trusted key, but explicit algorithm pinning also prevents the verifier from accepting an unintended signature algorithm.

35. **Why is disabling CSRF reasonable for this API, and when would that change?**
     The API uses stateless bearer tokens supplied in an authorization header rather than browser cookies. If authentication moves to ambient cookies, CSRF defenses must be revisited.

36. **What are the limitations of an in-memory login rate limiter?**
     It is bounded and inexpensive for a single local instance, but limits reset at restart and are not shared across instances; production deployments need a shared limiter or gateway controls.

37. **How did the seller-sales query avoid an N+1 pattern without double-counting orders?**
    It groups order items by order and uses a correlated `exists` check for a successful payment instead of joining payments into the aggregate. That keeps each item subtotal from multiplying when an order has multiple payment attempts.

38. **How did you verify the database optimization?**
    An integration test seeds five paid orders, clears the persistence context and Hibernate statistics, invokes the report service, then asserts both financial totals and SQL statement counts. Seller sales dropped from seven statements to two for that fixture.

39. **What does frontend route-level lazy loading improve, and what does it not prove?**
    It reduces the initial entry bundle by splitting customer, seller, and admin pages into demand-loaded chunks. A production build confirms emitted bundle sizes, but it does not by itself establish real-user latency or network performance.

40. **Why keep the H2 database and backend ports private in the local Compose network?**
    The frontend is the only service published to the host, and Nginx proxies API requests over the internal service network. This reduces accidental host exposure of local data services; the H2 setup remains for local development, not production.

41. **What does a Compose health check establish?**
    It gives Compose a readiness signal before starting dependent services. Its value depends on the probe: checking a database query is stronger than checking only an open port, and actual container health still needs runtime verification.

42. **How does request correlation work without trusting the caller?**
    A servlet filter generates a UUID for each request instead of accepting a caller-provided ID. It returns the value in `X-Request-ID`, places it in MDC for log correlation, and restores MDC state after the request so pooled threads do not leak context.

43. **Why is this project not yet production-ready despite passing local tests?**
    Local tests verify the H2-backed application and frontend, not MySQL migration compatibility, container runtime, TLS, backups, monitoring, production load, or deployment operations. Spring Boot 2.7.18 is also past open-source support, and no Java dependency CVE scan has been completed.

44. **Why reject an inverted report date range at the service boundary?**
    A `from` date later than `to` is invalid regardless of which controller calls the report. Service-level validation prevents it from silently returning an empty page and keeps both order and payment report behavior consistent.
