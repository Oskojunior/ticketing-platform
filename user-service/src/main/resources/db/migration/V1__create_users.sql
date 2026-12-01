CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    -- stored normalized (trimmed, lower case), so a plain unique constraint is enough
    email         VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('USER', 'ORGANIZER')),
    created_at    TIMESTAMPTZ  NOT NULL
);
