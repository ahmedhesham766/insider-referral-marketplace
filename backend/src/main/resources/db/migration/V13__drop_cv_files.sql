-- CVs are only links now (candidate_cvs, V10). Remove what was left of uploaded CV files.
ALTER TABLE candidate_profiles DROP COLUMN default_cv_file_id;
ALTER TABLE referral_requests DROP COLUMN cv_file_id;

-- No table points at CV files any more (chat, proofs and reports never accepted them).
DELETE FROM files WHERE purpose = 'CV';

DELETE FROM settings WHERE key = 'cv.maxBytes';
