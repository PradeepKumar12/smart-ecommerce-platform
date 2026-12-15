-- Problem: List simulated notifications for a recipient, newest first.
-- Query: Bind ? to a recipient address.
SELECT type, subject, body, created_at
FROM notifications
WHERE recipient = ?
ORDER BY created_at DESC, id DESC;

-- Explanation: Each row is a locally recorded simulation, not proof of email delivery.
-- Expected output example:
-- type            | subject            | body                                         | created_at
-- PAYMENT_REFUNDED | Payment refunded   | Payment for order #12 was refunded. Amount: 25.00 | 2026-03-01 10:00:00

-- Problem: Count the simulated notification records by event type.
SELECT type, COUNT(*) AS notification_count
FROM notifications
GROUP BY type
ORDER BY type;

-- Explanation: The count includes only successfully persisted notification records.
-- Expected output example:
-- type               | notification_count
-- ORDER_CONFIRMATION | 1
-- PAYMENT_SUCCESS    | 1
