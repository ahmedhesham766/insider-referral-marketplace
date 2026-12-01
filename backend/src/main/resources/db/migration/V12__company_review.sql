-- Companies people add themselves wait for an admin (who can approve or fix the name). Existing ones stay approved.
ALTER TABLE companies ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'APPROVED';
ALTER TABLE companies ALTER COLUMN status SET DEFAULT 'PENDING';
ALTER TABLE companies ADD COLUMN created_by BIGINT REFERENCES users(id);
ALTER TABLE companies ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now();
