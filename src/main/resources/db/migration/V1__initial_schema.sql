CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(30),
    role VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN', 'HOSPITAL_STAFF'))
);

CREATE INDEX idx_users_role ON users (role);

CREATE TABLE hospitals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100),
    phone VARCHAR(30),
    email VARCHAR(180),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_hospitals_city ON hospitals (city);

CREATE TABLE donors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    blood_group VARCHAR(20) NOT NULL,
    availability_status VARCHAR(20) NOT NULL,
    city VARCHAR(100),
    last_donation_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_donors_user UNIQUE (user_id),
    CONSTRAINT fk_donors_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_donors_blood_group CHECK (blood_group IN ('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE')),
    CONSTRAINT chk_donors_availability CHECK (availability_status IN ('AVAILABLE', 'UNAVAILABLE', 'PAUSED'))
);

CREATE INDEX idx_donors_blood_group ON donors (blood_group);
CREATE INDEX idx_donors_availability ON donors (availability_status);
CREATE INDEX idx_donors_city ON donors (city);

CREATE TABLE blood_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requester_id BIGINT NOT NULL,
    hospital_id BIGINT,
    blood_group VARCHAR(20) NOT NULL,
    units_required INT NOT NULL,
    urgency VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    description VARCHAR(1000),
    needed_by DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_requests_requester FOREIGN KEY (requester_id) REFERENCES users (id),
    CONSTRAINT fk_requests_hospital FOREIGN KEY (hospital_id) REFERENCES hospitals (id),
    CONSTRAINT chk_requests_units CHECK (units_required > 0),
    CONSTRAINT chk_requests_blood_group CHECK (blood_group IN ('A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE')),
    CONSTRAINT chk_requests_urgency CHECK (urgency IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_requests_status CHECK (status IN ('OPEN', 'PARTIALLY_FULFILLED', 'FULFILLED', 'CANCELLED', 'EXPIRED'))
);

CREATE INDEX idx_requests_status_urgency ON blood_requests (status, urgency);
CREATE INDEX idx_requests_blood_group ON blood_requests (blood_group);
CREATE INDEX idx_requests_hospital ON blood_requests (hospital_id);
CREATE INDEX idx_requests_requester ON blood_requests (requester_id);

CREATE TABLE request_responses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_id BIGINT NOT NULL,
    donor_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(500),
    responded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_response_request_donor UNIQUE (request_id, donor_id),
    CONSTRAINT fk_responses_request FOREIGN KEY (request_id) REFERENCES blood_requests (id),
    CONSTRAINT fk_responses_donor FOREIGN KEY (donor_id) REFERENCES donors (id),
    CONSTRAINT chk_responses_status CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'WITHDRAWN', 'COMPLETED'))
);

CREATE INDEX idx_responses_request_status ON request_responses (request_id, status);
CREATE INDEX idx_responses_donor ON request_responses (donor_id);

CREATE TABLE donations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    donor_id BIGINT NOT NULL,
    request_id BIGINT,
    hospital_id BIGINT,
    donation_date DATE NOT NULL,
    units_donated INT NOT NULL,
    notes VARCHAR(500),
    CONSTRAINT fk_donations_donor FOREIGN KEY (donor_id) REFERENCES donors (id),
    CONSTRAINT fk_donations_request FOREIGN KEY (request_id) REFERENCES blood_requests (id),
    CONSTRAINT fk_donations_hospital FOREIGN KEY (hospital_id) REFERENCES hospitals (id),
    CONSTRAINT chk_donations_units CHECK (units_donated > 0)
);

CREATE INDEX idx_donations_donor_date ON donations (donor_id, donation_date);
CREATE INDEX idx_donations_request ON donations (request_id);

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id) REFERENCES users (id)
);

CREATE INDEX idx_notifications_recipient_read ON notifications (recipient_id, is_read);
CREATE INDEX idx_notifications_created_at ON notifications (created_at);

CREATE TABLE user_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    reported_user_id BIGINT,
    request_id BIGINT,
    reason VARCHAR(1000) NOT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT fk_reports_reported_user FOREIGN KEY (reported_user_id) REFERENCES users (id),
    CONSTRAINT fk_reports_request FOREIGN KEY (request_id) REFERENCES blood_requests (id)
);

CREATE INDEX idx_reports_status ON user_reports (resolved);
CREATE INDEX idx_reports_reporter ON user_reports (reporter_id);
CREATE INDEX idx_reports_reported_user ON user_reports (reported_user_id);
