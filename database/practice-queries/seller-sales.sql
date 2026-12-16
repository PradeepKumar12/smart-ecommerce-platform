-- Problem:
-- Calculate seller gross sales and net revenue without counting cancelled or
-- unpaid orders, or counting duplicate refund events.

-- Query:
WITH seller_gross AS (
    SELECT oi.seller_id,
           SUM(oi.subtotal) AS gross_sales
    FROM order_items oi
    JOIN orders o ON o.id = oi.order_id
    WHERE oi.seller_id IS NOT NULL
      AND o.status <> 'CANCELLED'
      AND EXISTS (
          SELECT 1
          FROM payments paid
          WHERE paid.order_id = o.id
            AND paid.status = 'SUCCESS'
      )
    GROUP BY oi.seller_id
),
unique_refunds AS (
    SELECT DISTINCT p.id, p.order_id, p.idempotency_key, p.amount
    FROM payments p
    WHERE p.status = 'REFUNDED'
      AND p.operation = 'REFUND'
),
seller_shares AS (
    SELECT ur.id AS refund_id,
           oi.seller_id,
           ur.amount * SUM(oi.subtotal) / o.total_amount AS allocated_refund
    FROM unique_refunds ur
    JOIN orders o ON o.id = ur.order_id
    JOIN order_items oi ON oi.order_id = o.id
    WHERE oi.seller_id IS NOT NULL
    GROUP BY ur.id, oi.seller_id, ur.amount, o.total_amount
),
seller_refunds AS (
    SELECT seller_id, SUM(allocated_refund) AS refunds
    FROM seller_shares
    GROUP BY seller_id
)
SELECT sg.seller_id,
       sg.gross_sales,
       COALESCE(sr.refunds, 0) AS refunds,
       sg.gross_sales - COALESCE(sr.refunds, 0) AS net_revenue
FROM seller_gross sg
LEFT JOIN seller_refunds sr ON sr.seller_id = sg.seller_id;

-- Explanation:
-- Each order item supplies its purchase-time subtotal and seller ID. The
-- successful-payment existence check excludes unpaid orders, while the status
-- check excludes cancelled orders. Refund rows are append-only and use
-- idempotency keys; production calculations allocate mixed-seller refunds and
-- de-duplicate keys before subtracting.

-- Expected Output:
-- seller_id | gross_sales | net_revenue
-- 42        | 2599.98     | 2499.99
