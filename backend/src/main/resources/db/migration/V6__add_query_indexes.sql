CREATE INDEX idx_orders_user_created_at
    ON orders (user_id, created_at);

CREATE INDEX idx_order_items_order_id
    ON order_items (order_id);

CREATE INDEX idx_products_price
    ON products (price);
