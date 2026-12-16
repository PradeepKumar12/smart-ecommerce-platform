CREATE INDEX idx_order_items_seller_order
    ON order_items (seller_id, order_id);

CREATE INDEX idx_payments_order_status
    ON payments (order_id, status);

CREATE INDEX idx_payments_refund_status_operation_order
    ON payments (status, operation, order_id);
