-- Shared rate-limit counters so limits hold across several backend instances.
CREATE TABLE rate_limits (
    key          VARCHAR(255) PRIMARY KEY,
    window_start TIMESTAMPTZ  NOT NULL,
    count        INT          NOT NULL
);
CREATE INDEX idx_rate_limits_window ON rate_limits(window_start);
