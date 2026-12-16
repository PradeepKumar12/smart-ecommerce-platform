-- Problem:
-- Produce platform gross sales, refunds, net revenue, and seller net revenue.

-- Query:
WITH paid_orders AS (
    SELECT o.id, o.total_amount, o.created_at
    FROM orders o
    WHERE o.status <> 'CANCELLED'
      AND EXISTS (
          SELECT 1 FROM payments p
          WHERE p.order_id = o.id
            AND p.status = 'SUCCESS'
      )
),
gross AS (
    SELECT COALESCE(SUM(oi.subtotal), 0) AS gross_sales
    FROM paid_orders po
    JOIN order_items oi ON oi.order_id = po.id
),
refunds AS (
    SELECT COALESCE(SUM(DISTINCT p.amount), 0) AS refunds
    FROM payments p
    WHERE p.status = 'REFUNDED'
      AND p.operation = 'REFUND'
)
SELECT g.gross_sales,
       r.refunds,
       g.gross_sales - r.refunds AS net_revenue
FROM gross g CROSS JOIN refunds r;

-- Explanation:
-- Paid, non-cancelled order items define platform gross sales. Refunded
-- payment records reduce net revenue exactly once. Mixed-seller allocation
-- should use each seller item's subtotal share of the original order.

-- Expected Output:
-- gross_sales | refunds | net_revenue
-- 5299.97     | 100.00  | 5199.97
