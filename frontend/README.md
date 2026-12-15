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

- Products: search and filter the public catalog, paginate results, and add products to the bag when signed in.
- Register and login: create an account through `/api/auth/register`, then authenticate through `/api/auth/login`.
- Cart: review items, change quantities, remove items, and create an order through checkout.
- Orders: view the authenticated account's order history.

JWTs are kept in tab-scoped `sessionStorage` and attached to protected API requests. Cart and order pages require authentication.
The shared Axios client unwraps successful `{ success, timestamp, data }` API envelopes; error bodies retain their server-provided shape.

## Validate

```powershell
npm.cmd test
npm.cmd run build
```
