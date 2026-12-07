CREATE TABLE reservations (
    id         UUID        PRIMARY KEY,
    user_id    UUID        NOT NULL,
    status     VARCHAR(16) NOT NULL CHECK (status IN ('HELD', 'CONFIRMED', 'RELEASED')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

-- The expiry job only looks for HELD rows past expires_at; a partial index stays small
CREATE INDEX idx_reservations_held_expiry ON reservations (expires_at) WHERE status = 'HELD';

CREATE TABLE reservation_items (
    reservation_id UUID    NOT NULL REFERENCES reservations (id) ON DELETE CASCADE,
    ticket_type_id UUID    NOT NULL REFERENCES ticket_types (id) ON DELETE CASCADE,
    quantity       INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (reservation_id, ticket_type_id)
);

CREATE INDEX idx_reservation_items_ticket_type ON reservation_items (ticket_type_id);
