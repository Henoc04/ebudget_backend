-- ============================================================
-- Center Service — Schéma initial complet
-- DB : center
-- ============================================================

CREATE TABLE IF NOT EXISTS region (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    code       VARCHAR(20)  NOT NULL UNIQUE,
    manager_id BIGINT,
    type       VARCHAR(20),
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS center (
    id         BIGSERIAL     PRIMARY KEY,
    name       VARCHAR(255)  NOT NULL,
    location   VARCHAR(255),
    manager    VARCHAR(255),
    manager_id BIGINT,
    amount     DECIMAL(19,2),
    iban       VARCHAR(34),
    add_date   TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    region_id  BIGINT        REFERENCES region(id) ON DELETE SET NULL,
    type       VARCHAR(30)   NOT NULL DEFAULT 'CENTRE'
                             CHECK (type IN ('CENTRE', 'DISTRICT', 'REGION'))
);

-- ── Index ────────────────────────────────────────────────────

CREATE INDEX IF NOT EXISTS idx_region_code        ON region(code);
CREATE INDEX IF NOT EXISTS idx_center_name        ON center(name);
CREATE INDEX IF NOT EXISTS idx_center_created_by  ON center(created_by);
CREATE INDEX IF NOT EXISTS idx_center_add_date    ON center(add_date);
CREATE INDEX IF NOT EXISTS idx_center_region_id   ON center(region_id);
CREATE INDEX IF NOT EXISTS idx_center_type        ON center(type);
CREATE INDEX IF NOT EXISTS idx_center_manager_id  ON center(manager_id);