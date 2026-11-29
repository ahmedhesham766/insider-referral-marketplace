-- Accounts no longer have a phone number: no SMS codes, blocks stick by email + LinkedIn.
DROP TABLE phone_otps;
ALTER TABLE users DROP COLUMN phone;
ALTER TABLE users DROP COLUMN phone_verified;
ALTER TABLE blacklist ADD COLUMN email VARCHAR(255);
UPDATE blacklist b SET email = u.email FROM users u WHERE u.id = b.user_id;
DROP INDEX IF EXISTS idx_blacklist_phone;
ALTER TABLE blacklist DROP COLUMN phone;
CREATE INDEX idx_blacklist_email ON blacklist(lower(email));
DELETE FROM settings WHERE key = 'phone.otpTtlMinutes';
