CREATE TABLE orders (
    id             UUID PRIMARY KEY,
    customer_id    VARCHAR(64)  NOT NULL,
    sku            VARCHAR(64)  NOT NULL,
    quantity       INT          NOT NULL,
    amount_cents   BIGINT       NOT NULL,
    status         VARCHAR(16)  NOT NULL,
    placed_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_orders_customer_id ON orders (customer_id);
