# PHASE-5: CART MODULE

Implement Cart.

Create:

- Cart
- CartItem

Features:

- Add Product To Cart
- Remove Product From Cart
- Update Quantity
- View Cart (with line totals and cart total as BigDecimal)

The cart always belongs to the authenticated user. Never accept a userId from the client.

Validation:

- Product Exists
- Quantity > 0
- Quantity does not exceed available stock (soft check; hard check happens at checkout)
- User Ownership (user can only touch their own cart and items)
- Adding the same product again increases the existing line

Add:

- Flyway migration
- Service, controller and ownership tests (including 403/404 for another user's cart item)
- Documentation

Stop after Cart Module.
