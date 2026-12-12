CREATE TABLE order_lines (
    order_id   BIGINT NOT NULL REFERENCES orders (id),
    sku        TEXT   NOT NULL REFERENCES products (sku),
    quantity   INT    NOT NULL,
    unit_price BIGINT NOT NULL,
    PRIMARY KEY (order_id, sku)
);