-- Problem: Display the purchase-time product details for one order.
-- Query: Bind ? to the order ID.
SELECT product_id, product_name, unit_price, quantity, subtotal
FROM order_items
WHERE order_id = ?
ORDER BY id;

-- Explanation: Snapshot columns retain their checkout values even if the
-- product's current name or price later changes.
-- Expected output example:
-- product_id | product_name | unit_price | quantity | subtotal
--          3 | Book         |      20.00 |        2 |    40.00
