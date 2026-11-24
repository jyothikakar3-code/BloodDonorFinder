ALTER TABLE users ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN status_changed_at TIMESTAMP NULL;
ALTER TABLE users ADD COLUMN status_changed_by_user_id BIGINT NULL;
ALTER TABLE users ADD COLUMN status_reason VARCHAR(500) NULL;
ALTER TABLE users
    ADD CONSTRAINT fk_users_status_changed_by
    FOREIGN KEY (status_changed_by_user_id) REFERENCES users (id);
CREATE INDEX idx_users_active ON users (active);

CREATE TABLE admin_bootstrap_state (
    id TINYINT PRIMARY KEY,
    bootstrap_completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMP NULL,
    completed_by_user_id BIGINT NULL,
    CONSTRAINT chk_admin_bootstrap_singleton CHECK (id = 1),
    CONSTRAINT fk_admin_bootstrap_completed_by
        FOREIGN KEY (completed_by_user_id) REFERENCES users (id)
);
INSERT INTO admin_bootstrap_state (id, bootstrap_completed) VALUES (1, FALSE);

ALTER TABLE donations ADD COLUMN recorded_by_user_id BIGINT NULL;
ALTER TABLE donations ADD COLUMN recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE donations
    ADD CONSTRAINT fk_donations_recorded_by
    FOREIGN KEY (recorded_by_user_id) REFERENCES users (id);
ALTER TABLE donations
    ADD CONSTRAINT uk_donations_donor_request UNIQUE (donor_id, request_id);
CREATE INDEX idx_donations_recorded_by ON donations (recorded_by_user_id);

ALTER TABLE user_reports ADD COLUMN moderation_status VARCHAR(30) NOT NULL DEFAULT 'PENDING';
ALTER TABLE user_reports ADD COLUMN reviewed_by_user_id BIGINT NULL;
ALTER TABLE user_reports ADD COLUMN reviewed_at TIMESTAMP NULL;
ALTER TABLE user_reports ADD COLUMN moderation_note VARCHAR(1000) NULL;
ALTER TABLE user_reports
    ADD CONSTRAINT fk_reports_reviewed_by
    FOREIGN KEY (reviewed_by_user_id) REFERENCES users (id);
ALTER TABLE user_reports
    ADD CONSTRAINT chk_reports_moderation_status
    CHECK (moderation_status IN ('PENDING', 'RESOLVED', 'DISMISSED'));
CREATE INDEX idx_reports_moderation_status ON user_reports (moderation_status);

CREATE TABLE report_moderation_actions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    action VARCHAR(40) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_report_actions_report FOREIGN KEY (report_id) REFERENCES user_reports (id),
    CONSTRAINT fk_report_actions_reviewer FOREIGN KEY (reviewer_id) REFERENCES users (id),
    CONSTRAINT chk_report_actions_action CHECK (action IN ('RESOLVED', 'DISMISSED', 'SUSPENDED_REPORTED_USER'))
);
CREATE INDEX idx_report_actions_report_created ON report_moderation_actions (report_id, created_at);
