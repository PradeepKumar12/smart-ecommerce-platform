-- Problem: List one customer's orders, newest first.
-- Query: Bind ? to the customer user ID.
SELECT id, status, total_amount, created_at
FROM orders
WHERE user_id = ?
ORDER BY created_at DESC, id DESC;

-- Explanation: Filtering by user_id scopes the results to one customer.
-- The ID breaks ties when two orders share a creation timestamp.
-- Expected output example:
-- id | status    | total_amount | created_at
-- 12 | PENDING   |        45.25 | 2026-03-02 10:00:00
--  8 | DELIVERED |        12.50 | 2026-03-01 09:00:00
