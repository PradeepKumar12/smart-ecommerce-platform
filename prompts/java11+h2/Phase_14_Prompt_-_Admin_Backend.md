# PHASE-14: ADMIN BACKEND AND AUTHORIZATION

Implement admin backend. All endpoints under `/api/admin/**` require ROLE_ADMIN.

Admin account:

- First admin is created on startup only when ADMIN_EMAIL and ADMIN_PASSWORD environment variables are set. No password in code or migrations. Skip silently if an admin already exists.
- Admin cannot be created through public registration.

APIs:

- Customer management (list, view, enable/disable)
- Seller management (list, view, suspend/activate)
- Product management (list all, disable, delete)
- Order monitoring (list, filter by status/date, details)
- Inventory monitoring (low stock across platform)
- Payment monitoring (list, filter, refund via existing Phase 8 logic)
- Platform sales reports (daily, monthly, per seller; gross, refunds, net)

Rules:

- Pagination on every list endpoint.
- A disabled user cannot log in.
- Admin actions that change data are logged (who, what, when) without sensitive data.
- Admin cannot disable their own account.

Add:

- Authorization tests (customer and seller get 403, anonymous gets 401, admin gets 200)
- Integration tests

Update documentation.

Stop after Admin Backend.
