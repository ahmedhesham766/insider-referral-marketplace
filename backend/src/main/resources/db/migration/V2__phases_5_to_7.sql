-- Phases 5-7: chat, payments, reports/blocking, ratings.

-- CANCELLED: terminal status for requests of a candidate blocked by an admin (no refund).
DROP INDEX uq_request_active;
CREATE UNIQUE INDEX uq_request_active ON referral_requests(candidate_id, opportunity_id)
    WHERE status NOT IN ('REJECTED','EXPIRED','CLOSED_BY_REFERRER','OPPORTUNITY_DELETED','NOT_SELECTED','COMPLETED','CANCELLED');

-- Payment reminders (automatic day 1/3/7 + the referrer's "Remind candidate" button).
ALTER TABLE payments ADD COLUMN last_reminder_at TIMESTAMPTZ;
ALTER TABLE payments ADD COLUMN reminder_count INT NOT NULL DEFAULT 0;
ALTER TABLE payments ADD COLUMN provider VARCHAR(32) NOT NULL DEFAULT 'MANUAL_INSTAPAY';
CREATE INDEX idx_payments_status ON payments(status);

ALTER TABLE commission_dues ADD COLUMN confirmed_at TIMESTAMPTZ;
ALTER TABLE commission_dues ADD COLUMN overdue_notified BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX idx_commission_referrer ON commission_dues(referrer_id, status, due_at);

CREATE INDEX idx_reports_status ON reports(status, created_at);
CREATE INDEX idx_reports_request ON reports(request_id);
CREATE INDEX idx_proofs_request ON proofs(request_id);
CREATE INDEX idx_ratings_to_user ON ratings(to_user);

-- Blocking metadata
ALTER TABLE users ADD COLUMN blocked_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN blocked_reason TEXT;
ALTER TABLE blacklist ADD COLUMN user_id BIGINT REFERENCES users(id);
