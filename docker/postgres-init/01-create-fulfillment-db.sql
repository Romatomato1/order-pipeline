-- Each service owns its own database, mirroring how they'd own separate
-- schemas/instances in a real deployment; they only communicate via Kafka.
CREATE DATABASE fulfillmentdb;
