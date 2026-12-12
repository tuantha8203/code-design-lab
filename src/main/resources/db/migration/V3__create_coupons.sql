CREATE TABLE coupons (
    code         TEXT PRIMARY KEY,
    type         TEXT   NOT NULL,
    value        BIGINT NOT NULL,
    max_discount BIGINT NOT NULL,
    expires_on   DATE   NOT NULL,
    min_order    BIGINT NOT NULL,
    max_uses     INT    NOT NULL
);