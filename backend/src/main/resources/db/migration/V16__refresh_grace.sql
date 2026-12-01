-- When a refresh token was exchanged for a new one. A second use within a few seconds is the same browser
-- (two tabs, or parallel requests after a reload), not a stolen token.
ALTER TABLE refresh_tokens ADD COLUMN rotated_at TIMESTAMPTZ;
