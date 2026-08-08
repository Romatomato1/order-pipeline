CREATE TABLE processed_events (
    event_id     UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE fulfillments (
    order_id     UUID PRIMARY KEY,
    status       VARCHAR(16) NOT NULL,
    fulfilled_at TIMESTAMPTZ NOT NULL
);
