CREATE TABLE orders (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer    TEXT   NOT NULL,
    status      TEXT   NOT NULL,
    coupon_code TEXT   REFERENCES coupons (code),
    subtotal    BIGINT NOT NULL,
    discount    BIGINT NOT NULL,
    shipping    BIGINT NOT NULL,
    total       BIGINT NOT NULL,
    created_on  DATE   NOT NULL
);