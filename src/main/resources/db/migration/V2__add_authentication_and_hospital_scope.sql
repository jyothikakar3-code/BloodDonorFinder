ALTER TABLE users ADD COLUMN password_hash VARCHAR(100);
ALTER TABLE users ADD COLUMN hospital_id BIGINT;

ALTER TABLE users
    ADD CONSTRAINT fk_users_hospital
    FOREIGN KEY (hospital_id) REFERENCES hospitals (id);

CREATE INDEX idx_users_hospital ON users (hospital_id);
