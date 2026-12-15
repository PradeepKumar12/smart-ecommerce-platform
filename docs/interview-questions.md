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
