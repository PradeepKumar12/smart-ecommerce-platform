# NOVA Market frontend

React, TypeScript, and Vite frontend for the Smart E-Commerce Platform.

## Run locally

Start the Spring Boot backend on port `8080`, then run:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Vite serves the frontend on `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`. Copy `.env.example` to `.env.local` to override `VITE_API_BASE_URL` or `VITE_BACKEND_URL`.

## Available screens

- Products: search and filter the public catalog, paginate results, view product details, and add products to the bag when signed in.
- Register and login: create an account through `/api/auth/register`, then authenticate through `/api/auth/login`.
- Cart and checkout: review items, create an order, and simulate a successful or failed payment.
- Orders: view history, details and status, or cancel an eligible order. Cancellation does not automatically refund a payment.
- Profile: view the current account returned by `/api/auth/me`.
- Seller Center: `/seller/login` and `/seller/register` provide seller authentication and registration. Seller routes require the `SELLER` role in the browser and remain enforced by backend authorization.
- Seller dashboard: overview stock, sold quantity, orders and net revenue; manage owned products and inventory; view own order items and daily/monthly reports.
- Admin portal: sign in at `/admin/login` with an operator-provisioned `ADMIN` account; inspect platform totals and revenue; manage customer/seller access and products; monitor low stock, orders and payments; issue confirmed simulated refunds and review platform sales reports. Admin pages use the shared authenticated API client and enforce a browser role guard for navigation only; backend authorization remains authoritative.

JWTs are kept in tab-scoped `sessionStorage` and attached to protected API requests. Cart, checkout, order and profile pages require authentication. A `401` for the current session clears it and redirects to the matching login page, including the admin login. Browser storage is accessible to scripts on the same origin; protect the application against cross-site scripting.
The shared Axios client unwraps successful `{ success, timestamp, data }` API envelopes; error bodies retain their server-provided shape.

Payment is simulated only. The frontend stores an unconfirmed payment's idempotency key and outcome in tab-scoped session storage for the same user and order. After a reload it reconciles the latest payment or retries the same request; a known failed payment uses a new key for a retry. Storage loss, clearing the tab, or switching devices prevents that local recovery, so check the order and payment state before trying again. Order creation itself is not idempotent: if checkout cannot be confirmed, check order history before retrying.

`VITE_` variables are public browser configuration; never put secrets in them.

## Validate

```powershell
npm.cmd test
npm.cmd run build
npm.cmd run lint
```
