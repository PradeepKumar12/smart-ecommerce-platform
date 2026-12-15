# PHASE-11: CUSTOMER FRONTEND

Create the React + TypeScript + Vite frontend in `frontend/`.

Structure: `src/customer/`, `src/shared/` (create `seller/` and `admin/` later, not now).

Pages:

- Login
- Register
- Products (search, price filter, sorting, pagination from Phase 10)
- Product Details
- Cart
- Checkout (with simulated payment and Idempotency-Key)
- Orders (history, details, status tracking, cancel)
- Profile (basic, from GET /api/auth/me)

Create:

- Axios Client (base URL from VITE_API_BASE_URL, request interceptor adds the token, 401 interceptor clears the token and redirects to login)
- API Service Layer (authApi, productApi, cartApi, orderApi, paymentApi; typed request and response interfaces)
- Auth Context (login, register, logout, current user, role)
- Protected Routes (redirect unauthenticated users)
- Reusable components (Button, Input, Loader, ErrorMessage, Pagination, ProductCard)

Backend support needed:

- Use the Vite dev proxy for /api (http://localhost:8080). If CORS is needed, add a minimal dev-only config. Full CORS hardening happens in Phase 18.

Rules:

- No plain JS files. TypeScript strict mode on.
- Show loading, empty and error states.
- Never put secrets in VITE_ variables.

Add:

- Vitest + React Testing Library component tests (login form, protected route, product list, cart)
- `.env.example` for frontend

Verify: `npm run build` and `npm run lint` from frontend/. Report real results.

Update documentation.

Stop after Customer Frontend.
