-- Problem: Show the stock movement history for a product in recorded order.
-- Query: Bind ? to the product ID.
SELECT product_id, order_id, quantity_change, reason, created_at
FROM inventory_movements
WHERE product_id = ?
ORDER BY id;

-- Explanation: Positive changes add stock; negative changes remove stock.
-- An opening balance starts history at migration or product creation.
-- Expected output example:
-- product_id | order_id | quantity_change | reason             | created_at
--          3 | NULL     |               5 | OPENING_BALANCE    | 2026-03-01 09:00:00
--          3 | 12       |              -2 | ORDER_CHECKOUT     | 2026-03-02 10:00:00
--          3 | 12       |               2 | ORDER_CANCELLATION | 2026-03-02 11:00:00
