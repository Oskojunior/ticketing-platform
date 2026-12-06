CREATE TABLE events (
    id           UUID          PRIMARY KEY,
    organizer_id UUID          NOT NULL,
    name         VARCHAR(200)  NOT NULL,
    description  VARCHAR(2000),
    venue        VARCHAR(200)  NOT NULL,
    starts_at    TIMESTAMPTZ   NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    version      BIGINT        NOT NULL
);

CREATE INDEX idx_events_starts_at ON events (starts_at, id);

CREATE TABLE ticket_types (
    id             UUID          PRIMARY KEY,
    event_id       UUID          NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    name           VARCHAR(100)  NOT NULL,
    price          NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    total_quantity INTEGER       NOT NULL CHECK (total_quantity > 0),
    available      INTEGER       NOT NULL,
    CONSTRAINT chk_available_range CHECK (available >= 0 AND available <= total_quantity),
    CONSTRAINT uq_ticket_type_name UNIQUE (event_id, name)
);

CREATE INDEX idx_ticket_types_event_id ON ticket_types (event_id);
