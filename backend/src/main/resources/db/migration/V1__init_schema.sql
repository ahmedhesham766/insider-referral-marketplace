-- Insider Referral Marketplace: full MVP data model (spec §12).
-- Tables for later phases (chat, payments, reports, ratings) are created now so
-- later phases only add code, not breaking migrations.

CREATE TABLE files (
    id           BIGSERIAL PRIMARY KEY,
    owner_id     BIGINT       NOT NULL,
    storage_key  VARCHAR(512) NOT NULL UNIQUE,
    purpose      VARCHAR(32)  NOT NULL,
    original_name VARCHAR(255),
    mime         VARCHAR(128) NOT NULL,
    size         BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id             BIGSERIAL PRIMARY KEY,
    role           VARCHAR(16)  NOT NULL,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    phone          VARCHAR(32)  UNIQUE,
    phone_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    linkedin_url   VARCHAR(512) UNIQUE,
    status         VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    locale         VARCHAR(8)   NOT NULL DEFAULT 'ar',
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

ALTER TABLE files ADD CONSTRAINT fk_files_owner FOREIGN KEY (owner_id) REFERENCES users(id);

CREATE TABLE refresh_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE phone_otps (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    phone       VARCHAR(32)  NOT NULL,
    code_hash   VARCHAR(128) NOT NULL,
    attempts    INT          NOT NULL DEFAULT 0,
    consumed    BOOLEAN      NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE device_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    token       VARCHAR(512) NOT NULL UNIQUE,
    platform    VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE companies (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    name_key     VARCHAR(255) NOT NULL UNIQUE, -- lower-cased, trimmed name for dedup
    linkedin_url VARCHAR(512)
);

CREATE TABLE candidate_profiles (
    user_id            BIGINT PRIMARY KEY REFERENCES users(id),
    full_name          VARCHAR(255) NOT NULL,
    default_cv_file_id BIGINT REFERENCES files(id),
    points_balance     INT          NOT NULL,
    points_reset_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE candidate_interests (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT      NOT NULL REFERENCES users(id),
    role_category VARCHAR(64),
    company_id    BIGINT REFERENCES companies(id),
    seniority     VARCHAR(32),
    location      VARCHAR(128)
);
CREATE INDEX idx_interests_role ON candidate_interests(role_category);
CREATE INDEX idx_interests_company ON candidate_interests(company_id);

CREATE TABLE referrer_profiles (
    user_id             BIGINT PRIMARY KEY REFERENCES users(id),
    full_name           VARCHAR(255) NOT NULL,
    photo_file_id       BIGINT REFERENCES files(id),
    company_id          BIGINT REFERENCES companies(id),   -- filled during onboarding
    role_title          VARCHAR(255),
    display_mode        VARCHAR(16)  NOT NULL DEFAULT 'PUBLIC',
    verification_status VARCHAR(32)  NOT NULL DEFAULT 'UNVERIFIED',
    -- future: work-email verification ("Verified Employee" badge)
    work_email          VARCHAR(255),
    work_email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    payout_mode         VARCHAR(16)  NOT NULL DEFAULT 'DIRECT',
    instapay_number     VARCHAR(64)
);
CREATE INDEX idx_referrer_company ON referrer_profiles(company_id, verification_status);

CREATE TABLE verification_requests (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users(id),
    type         VARCHAR(32)  NOT NULL DEFAULT 'LINKEDIN_OTP',
    otp          VARCHAR(16)  NOT NULL,
    linkedin_url VARCHAR(512) NOT NULL,
    company_id   BIGINT       NOT NULL REFERENCES companies(id),
    role_title   VARCHAR(255) NOT NULL,
    status       VARCHAR(32)  NOT NULL,
    admin_id     BIGINT REFERENCES users(id),
    reason       TEXT,
    expires_at   TIMESTAMPTZ  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    decided_at   TIMESTAMPTZ
);
CREATE INDEX idx_verification_status ON verification_requests(status);

CREATE TABLE opportunities (
    id              BIGSERIAL PRIMARY KEY,
    company_id      BIGINT       NOT NULL REFERENCES companies(id),
    created_by      BIGINT       NOT NULL REFERENCES users(id),
    title           VARCHAR(255) NOT NULL,
    job_link        VARCHAR(1024),
    job_external_id VARCHAR(255),
    role_category   VARCHAR(64)  NOT NULL,
    seniority       VARCHAR(32),
    location        VARCHAR(128),
    description     TEXT,
    status          VARCHAR(16)  NOT NULL DEFAULT 'OPEN',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Dedup (§4.1): one OPEN opportunity per company + job link / job id.
CREATE UNIQUE INDEX uq_opp_open_link ON opportunities(company_id, lower(job_link))
    WHERE status = 'OPEN' AND job_link IS NOT NULL;
CREATE UNIQUE INDEX uq_opp_open_extid ON opportunities(company_id, lower(job_external_id))
    WHERE status = 'OPEN' AND job_external_id IS NOT NULL;
CREATE INDEX idx_opp_search ON opportunities(status, role_category, company_id);

CREATE TABLE referrer_offers (
    id             BIGSERIAL PRIMARY KEY,
    opportunity_id BIGINT      NOT NULL REFERENCES opportunities(id),
    referrer_id    BIGINT      NOT NULL REFERENCES users(id),
    price          NUMERIC(10,2) NOT NULL,
    capacity       INT         NOT NULL,
    accepted_count INT         NOT NULL DEFAULT 0,
    status         VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uq_offer_referrer ON referrer_offers(opportunity_id, referrer_id)
    WHERE status <> 'DELETED';

CREATE TABLE referral_requests (
    id                     BIGSERIAL PRIMARY KEY,
    offer_id               BIGINT       NOT NULL REFERENCES referrer_offers(id),
    opportunity_id         BIGINT       NOT NULL REFERENCES opportunities(id),
    candidate_id           BIGINT       NOT NULL REFERENCES users(id),
    referrer_id            BIGINT       NOT NULL REFERENCES users(id),
    cv_file_id             BIGINT       NOT NULL REFERENCES files(id),
    linkedin_url           VARCHAR(512) NOT NULL,
    message                TEXT,
    status                 VARCHAR(32)  NOT NULL,
    disputed               BOOLEAN      NOT NULL DEFAULT FALSE,
    price                  NUMERIC(10,2) NOT NULL,
    payout_mode            VARCHAR(16),          -- locked at ACCEPTED
    points_charged         INT          NOT NULL DEFAULT 0,
    points_refunded        BOOLEAN      NOT NULL DEFAULT FALSE,
    rejection_reason       VARCHAR(32),
    expires_at             TIMESTAMPTZ,
    interview_confirm_deadline TIMESTAMPTZ,      -- set when referrer claims interview
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version                BIGINT       NOT NULL DEFAULT 0
);
-- §6.1: one non-terminal request per (candidate, opportunity).
CREATE UNIQUE INDEX uq_request_active ON referral_requests(candidate_id, opportunity_id)
    WHERE status NOT IN ('REJECTED','EXPIRED','CLOSED_BY_REFERRER','OPPORTUNITY_DELETED','NOT_SELECTED','COMPLETED');
CREATE INDEX idx_request_expiry ON referral_requests(status, expires_at);
CREATE INDEX idx_request_referrer ON referral_requests(referrer_id, status);
CREATE INDEX idx_request_candidate ON referral_requests(candidate_id, status);

CREATE TABLE request_status_history (
    id          BIGSERIAL PRIMARY KEY,
    request_id  BIGINT      NOT NULL REFERENCES referral_requests(id),
    from_status VARCHAR(32),
    to_status   VARCHAR(32) NOT NULL,
    actor_id    BIGINT REFERENCES users(id),   -- NULL = system
    actor_type  VARCHAR(16) NOT NULL,
    reason_code VARCHAR(64),
    reason_text TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_history_request ON request_status_history(request_id, created_at);

CREATE TABLE chat_messages (
    id                 BIGSERIAL PRIMARY KEY,
    request_id         BIGINT      NOT NULL REFERENCES referral_requests(id),
    sender_id          BIGINT      NOT NULL REFERENCES users(id),
    body               TEXT,
    attachment_file_id BIGINT REFERENCES files(id),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_chat_request ON chat_messages(request_id, created_at);

CREATE TABLE proofs (
    id          BIGSERIAL PRIMARY KEY,
    request_id  BIGINT      NOT NULL REFERENCES referral_requests(id),
    uploaded_by BIGINT      NOT NULL REFERENCES users(id),
    type        VARCHAR(16) NOT NULL,
    file_id     BIGINT      NOT NULL REFERENCES files(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE payments (
    id                BIGSERIAL PRIMARY KEY,
    request_id        BIGINT        NOT NULL UNIQUE REFERENCES referral_requests(id),
    mode              VARCHAR(16)   NOT NULL,
    amount            NUMERIC(10,2) NOT NULL,
    commission_pct    NUMERIC(5,2)  NOT NULL,
    commission_amount NUMERIC(10,2) NOT NULL,
    payer_id          BIGINT        NOT NULL REFERENCES users(id),
    payee_id          BIGINT        NOT NULL REFERENCES users(id),
    status            VARCHAR(32)   NOT NULL,
    payout_reference  VARCHAR(255),
    confirmed_by      BIGINT REFERENCES users(id),
    due_at            TIMESTAMPTZ,
    paid_marked_at    TIMESTAMPTZ,
    confirmed_at      TIMESTAMPTZ,
    payout_at         TIMESTAMPTZ,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE commission_dues (
    id          BIGSERIAL PRIMARY KEY,
    referrer_id BIGINT        NOT NULL REFERENCES users(id),
    payment_id  BIGINT        NOT NULL REFERENCES payments(id),
    amount      NUMERIC(10,2) NOT NULL,
    status      VARCHAR(16)   NOT NULL,
    due_at      TIMESTAMPTZ   NOT NULL,
    proof_file_id BIGINT REFERENCES files(id),
    confirmed_by BIGINT REFERENCES users(id),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE reports (
    id          BIGSERIAL PRIMARY KEY,
    request_id  BIGINT      NOT NULL REFERENCES referral_requests(id),
    reporter_id BIGINT      NOT NULL REFERENCES users(id),
    reported_id BIGINT      NOT NULL REFERENCES users(id),
    reason      VARCHAR(32) NOT NULL,
    description TEXT,
    status      VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    resolution  TEXT,
    admin_id    BIGINT REFERENCES users(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ
);

CREATE TABLE report_attachments (
    report_id BIGINT NOT NULL REFERENCES reports(id),
    file_id   BIGINT NOT NULL REFERENCES files(id),
    PRIMARY KEY (report_id, file_id)
);

CREATE TABLE blacklist (
    id           BIGSERIAL PRIMARY KEY,
    phone        VARCHAR(32),
    linkedin_url VARCHAR(512),
    reason       TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_blacklist_phone ON blacklist(phone);
CREATE INDEX idx_blacklist_linkedin ON blacklist(linkedin_url);

CREATE TABLE ratings (
    id         BIGSERIAL PRIMARY KEY,
    request_id BIGINT   NOT NULL REFERENCES referral_requests(id),
    from_user  BIGINT   NOT NULL REFERENCES users(id),
    to_user    BIGINT   NOT NULL REFERENCES users(id),
    stars      SMALLINT NOT NULL CHECK (stars BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (request_id, from_user)
);

CREATE TABLE notifications (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    type         VARCHAR(64) NOT NULL,
    payload_json TEXT        NOT NULL,
    read_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_notifications_user ON notifications(user_id, created_at DESC);

CREATE TABLE settings (
    key   VARCHAR(128) PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE audit_log (
    id         BIGSERIAL PRIMARY KEY,
    actor_id   BIGINT REFERENCES users(id),
    action     VARCHAR(64)  NOT NULL,
    entity     VARCHAR(64)  NOT NULL,
    entity_id  BIGINT,
    data_json  TEXT,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
