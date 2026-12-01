-- The name InstaPay shows for the referrer's account (e.g. AHMED R**** J****), so the payer can check it before sending.
ALTER TABLE referrer_profiles ADD COLUMN instapay_name VARCHAR(64);
