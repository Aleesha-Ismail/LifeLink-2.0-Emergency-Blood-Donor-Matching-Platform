-- LifeLink 2.0 upgrade: token stores, hospital inventory, match lifecycle, indexes.

-- Users -------------------------------------------------------------------
ALTER TABLE users ADD COLUMN full_name VARCHAR(120);
ALTER TABLE users ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE;

-- Refresh tokens (hashed, rotated) ----------------------------------------
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

-- Password reset tokens (hashed, single use) ------------------------------
CREATE TABLE password_reset_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE INDEX idx_password_reset_user ON password_reset_tokens(user_id);

-- Hospital blood inventory ------------------------------------------------
CREATE TABLE blood_inventory (
    id BIGSERIAL PRIMARY KEY,
    hospital_id BIGINT NOT NULL,
    blood_type VARCHAR(10) NOT NULL,
    units INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uq_inventory_hospital_type UNIQUE (hospital_id, blood_type),
    CONSTRAINT fk_inventory_hospital FOREIGN KEY (hospital_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_inventory_units CHECK (units >= 0)
);

-- Match lifecycle ----------------------------------------------------------
UPDATE matches SET status = 'PROPOSED' WHERE status = 'PENDING';
UPDATE matches SET status = 'DECLINED' WHERE status = 'REJECTED';
ALTER TABLE matches ADD COLUMN distance_km DOUBLE PRECISION;
ALTER TABLE matches ADD COLUMN updated_at TIMESTAMP;
UPDATE matches SET updated_at = created_at WHERE updated_at IS NULL;

-- Blood requests ------------------------------------------------------------
ALTER TABLE blood_requests ADD COLUMN fulfilled_at TIMESTAMP;

-- Query indexes --------------------------------------------------------------
CREATE INDEX idx_donors_blood_available ON donors(blood_type, available);
CREATE INDEX idx_donors_coordinates ON donors(latitude, longitude);
CREATE INDEX idx_requests_status ON blood_requests(status);
CREATE INDEX idx_requests_created ON blood_requests(created_at);
CREATE INDEX idx_matches_request ON matches(request_id);
CREATE INDEX idx_matches_donor ON matches(donor_id);
CREATE INDEX idx_matches_status ON matches(status);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_timestamp ON audit_logs(timestamp);
