-- Job alerts can follow a technology or keyword (e.g. Java, React), matched in the opportunity's title and description.
ALTER TABLE candidate_interests ADD COLUMN keyword VARCHAR(40);
