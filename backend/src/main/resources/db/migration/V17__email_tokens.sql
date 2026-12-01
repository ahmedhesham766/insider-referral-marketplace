-- Email verification and password reset.
-- Accounts that existed before this change keep working as verified; new email/password sign-ups confirm their
-- address from a link (Google already confirmed the address for Google sign-ups).
ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE users SET email_verified = TRUE;

-- One-time links sent by email. Only a hash of the token is stored; the link carries the token itself.
CREATE TABLE account_tokens (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users(id),
    purpose    VARCHAR(24) NOT NULL,            -- VERIFY_EMAIL | RESET_PASSWORD
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_account_tokens_user ON account_tokens(user_id, purpose);
