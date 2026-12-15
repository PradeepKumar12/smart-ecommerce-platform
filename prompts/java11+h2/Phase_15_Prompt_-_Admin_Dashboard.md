# PHASE-15: ADMIN DASHBOARD

Add the admin area to the existing frontend in `src/admin/`. Reuse `src/shared/`.

Pages:

- Admin Login
- Dashboard Overview
- Customer Management
- Seller Management (suspend/activate)
- Product Management
- Inventory Monitoring
- Order Monitoring
- Payment Monitoring (with refund action and confirmation dialog)
- Platform Revenue Reports

Create:

- adminApi service layer with typed responses
- Protected admin routes
- Reusable data table with server-side pagination and filters

Rules:

- Confirm before destructive actions.
- Show loading, empty and error states.
- Backend remains the authority for authorization.

Add:

- Component tests (protected route, table pagination, confirmation dialog)

Verify: `npm run build`, `npm run lint`, `npm test`.

Update documentation.

Stop after Admin Dashboard.
