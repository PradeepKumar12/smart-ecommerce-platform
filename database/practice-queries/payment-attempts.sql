-- Problem: Show payment attempts and refunds for one order.
-- Query: Bind ? to the order ID.
SELECT id, order_id, operation, status, amount, failure_reason, created_at
FROM payments
WHERE order_id = ?
ORDER BY id;

-- Explanation: Refunds are separate records, not changes to the success row.
-- Expected output example:
-- id | order_id | operation | status   | amount | failure_reason            | created_at
--  1 |       12 | INITIATE  | FAILED   |  25.50 | Simulated payment failure | 2026-03-01 09:00:00
--  2 |       12 | RETRY     | SUCCESS  |  25.50 | NULL                      | 2026-03-01 09:01:00
--  3 |       12 | REFUND    | REFUNDED |  25.50 | NULL                      | 2026-03-01 10:00:00

-- Problem: Calculate recorded gross payments, refunds, and net for each order.
SELECT order_id,
       SUM(CASE WHEN status = 'SUCCESS' THEN amount ELSE 0 END) AS gross,
       SUM(CASE WHEN status = 'REFUNDED' THEN amount ELSE 0 END) AS refunds,
       SUM(CASE WHEN status = 'SUCCESS' THEN amount
                WHEN status = 'REFUNDED' THEN -amount ELSE 0 END) AS net
FROM payments
GROUP BY order_id;

-- Explanation: Failed attempts contribute nothing; refunds offset successes.
-- This does not account for cancellation or allocate revenue to sellers.
-- Expected output example:
-- order_id | gross | refunds |  net
--       12 | 25.50 |   25.50 | 0.00
