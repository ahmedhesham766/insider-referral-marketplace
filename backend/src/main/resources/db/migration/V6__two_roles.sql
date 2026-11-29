-- A user can be both candidate and referrer (one profile row each). users.role is the role used last;
-- each session (refresh token) remembers the role it is acting as.
ALTER TABLE refresh_tokens ADD COLUMN role VARCHAR(16);
