# PHASE-13: SELLER DASHBOARD

Add the seller area to the existing frontend in `src/seller/`. Reuse `src/shared/`. Do not create a new project.

Pages:

- Seller Login / Register
- Dashboard Overview (stock, sold quantity, total orders, earnings summary)
- My Products (list, add, edit, delete)
- Inventory (available stock, update stock, low stock alerts)
- Orders (own items only, status view)
- Sales Reports (daily, monthly)
- Revenue and Earnings (gross, refunds, net)

Create:

- sellerApi service layer with typed responses
- Protected seller routes (role check for UX; the backend stays the authority)
- Reusable table, chart/summary card and form components
- Chart library only if free and lightweight

Rules:

- Handle loading, empty and error states.
- A customer or admin opening a seller URL is redirected.
- Format money with Intl.NumberFormat and never do float math on money in the UI.

Add:

- Component tests (protected route, product form validation, dashboard cards, low stock list)

Verify: `npm run build`, `npm run lint`, `npm test`.

Update documentation.

Stop after Seller Dashboard.
