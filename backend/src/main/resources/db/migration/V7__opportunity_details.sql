-- More details on a post: internal (not publicly advertised) roles, employment type, work mode, deadline.
ALTER TABLE opportunities ADD COLUMN internal BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE opportunities ADD COLUMN employment_type VARCHAR(16);
ALTER TABLE opportunities ADD COLUMN work_mode VARCHAR(16);
ALTER TABLE opportunities ADD COLUMN application_deadline DATE;
