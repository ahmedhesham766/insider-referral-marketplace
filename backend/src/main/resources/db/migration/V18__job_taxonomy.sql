-- Job categories for every profession (see docs/job-taxonomy.md).
-- Profession = field -> specialization, plus the employer's industry and free skills. Admins add or hide
-- entries later from the admin pages; codes stay stable, names can change.

CREATE TABLE job_fields (
    id     BIGSERIAL PRIMARY KEY,
    code   VARCHAR(64)  NOT NULL UNIQUE,
    name   VARCHAR(120) NOT NULL,
    sort   INT          NOT NULL DEFAULT 0,
    active BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE TABLE job_specializations (
    id       BIGSERIAL PRIMARY KEY,
    field_id BIGINT       NOT NULL REFERENCES job_fields(id),
    code     VARCHAR(80)  NOT NULL UNIQUE,
    name     VARCHAR(120) NOT NULL,
    sort     INT          NOT NULL DEFAULT 0,
    active   BOOLEAN      NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_specializations_field ON job_specializations(field_id);
CREATE TABLE industries (
    id     BIGSERIAL PRIMARY KEY,
    code   VARCHAR(64)  NOT NULL UNIQUE,
    name   VARCHAR(120) NOT NULL,
    sort   INT          NOT NULL DEFAULT 0,
    active BOOLEAN      NOT NULL DEFAULT TRUE
);
-- free tags; key = lower-case, single-spaced name, so "Java" and "java" are one skill
CREATE TABLE skills (
    id   BIGSERIAL PRIMARY KEY,
    key  VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(40) NOT NULL
);

INSERT INTO job_fields (code, name, sort) VALUES ('software-and-it', 'Software & IT', 0);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'software-engineering', 'Software Engineering', 0),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'backend-development', 'Backend Development', 10),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'frontend-development', 'Frontend Development', 20),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'full-stack-development', 'Full-Stack Development', 30),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'mobile-development', 'Mobile Development', 40),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'devops-and-cloud', 'DevOps & Cloud', 50),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'qa-and-testing', 'QA & Testing', 60),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'embedded-software', 'Embedded Software', 70),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'game-development', 'Game Development', 80),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'cybersecurity', 'Cybersecurity', 90),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'it-support-and-infrastructure', 'IT Support & Infrastructure', 100),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'database-administration', 'Database Administration', 110),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'erp-and-crm-systems', 'ERP & CRM Systems', 120),
  ((SELECT id FROM job_fields WHERE code = 'software-and-it'), 'other-software-and-it', 'Other Software & IT', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('data-and-ai', 'Data & AI', 10);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'data-analysis', 'Data Analysis', 0),
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'data-science', 'Data Science', 10),
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'data-engineering', 'Data Engineering', 20),
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'machine-learning-and-ai', 'Machine Learning & AI', 30),
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'business-intelligence', 'Business Intelligence', 40),
  ((SELECT id FROM job_fields WHERE code = 'data-and-ai'), 'other-data-and-ai', 'Other Data & AI', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('engineering', 'Engineering', 20);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'mechanical-engineering', 'Mechanical Engineering', 0),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'civil-engineering', 'Civil Engineering', 10),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'structural-engineering', 'Structural Engineering', 20),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'electrical-engineering', 'Electrical Engineering', 30),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'electronics-engineering', 'Electronics Engineering', 40),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'communications-and-telecom-engineering', 'Communications & Telecom Engineering', 50),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'mechatronics-and-robotics', 'Mechatronics & Robotics', 60),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'chemical-engineering', 'Chemical Engineering', 70),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'petroleum-engineering', 'Petroleum Engineering', 80),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'industrial-engineering', 'Industrial Engineering', 90),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'biomedical-engineering', 'Biomedical Engineering', 100),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'aerospace-engineering', 'Aerospace Engineering', 110),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'environmental-engineering', 'Environmental Engineering', 120),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'materials-engineering', 'Materials Engineering', 130),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'hvac-and-mep-engineering', 'HVAC & MEP Engineering', 140),
  ((SELECT id FROM job_fields WHERE code = 'engineering'), 'other-engineering', 'Other Engineering', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('architecture-and-construction', 'Architecture & Construction', 30);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'architecture', 'Architecture', 0),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'interior-architecture', 'Interior Architecture', 10),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'site-engineering-and-supervision', 'Site Engineering & Supervision', 20),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'quantity-surveying', 'Quantity Surveying', 30),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'urban-planning', 'Urban Planning', 40),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'construction-management', 'Construction Management', 50),
  ((SELECT id FROM job_fields WHERE code = 'architecture-and-construction'), 'other-architecture-and-construction', 'Other Architecture & Construction', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('product-and-project-management', 'Product & Project Management', 40);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'product-and-project-management'), 'product-management', 'Product Management', 0),
  ((SELECT id FROM job_fields WHERE code = 'product-and-project-management'), 'project-management', 'Project Management', 10),
  ((SELECT id FROM job_fields WHERE code = 'product-and-project-management'), 'program-management', 'Program Management', 20),
  ((SELECT id FROM job_fields WHERE code = 'product-and-project-management'), 'agile-coaching-and-scrum', 'Agile Coaching & Scrum', 30),
  ((SELECT id FROM job_fields WHERE code = 'product-and-project-management'), 'other-product-and-project-management', 'Other Product & Project Management', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('design-and-creative', 'Design & Creative', 50);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'ui-ux-design', 'UI/UX Design', 0),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'graphic-design', 'Graphic Design', 10),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'industrial-and-product-design', 'Industrial & Product Design', 20),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'motion-and-video', 'Motion & Video', 30),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'photography', 'Photography', 40),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'fashion-design', 'Fashion Design', 50),
  ((SELECT id FROM job_fields WHERE code = 'design-and-creative'), 'other-design-and-creative', 'Other Design & Creative', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('marketing-and-communications', 'Marketing & Communications', 60);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'digital-marketing', 'Digital Marketing', 0),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'performance-and-growth-marketing', 'Performance & Growth Marketing', 10),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'content-and-social-media', 'Content & Social Media', 20),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'brand-marketing', 'Brand Marketing', 30),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'seo-and-sem', 'SEO & SEM', 40),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'pr-and-communications', 'PR & Communications', 50),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'market-research', 'Market Research', 60),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'trade-marketing', 'Trade Marketing', 70),
  ((SELECT id FROM job_fields WHERE code = 'marketing-and-communications'), 'other-marketing-and-communications', 'Other Marketing & Communications', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('sales-and-business-development', 'Sales & Business Development', 70);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'b2b-sales', 'B2B Sales', 0),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'retail-sales', 'Retail Sales', 10),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'account-management', 'Account Management', 20),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'business-development', 'Business Development', 30),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'pre-sales-and-solutions', 'Pre-sales & Solutions', 40),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'sales-operations', 'Sales Operations', 50),
  ((SELECT id FROM job_fields WHERE code = 'sales-and-business-development'), 'other-sales-and-business-development', 'Other Sales & Business Development', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('finance-and-accounting', 'Finance & Accounting', 80);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'accounting', 'Accounting', 0),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'audit', 'Audit', 10),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'financial-analysis-and-planning', 'Financial Analysis & Planning', 20),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'tax', 'Tax', 30),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'treasury', 'Treasury', 40),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'investment-banking', 'Investment Banking', 50),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'corporate-banking', 'Corporate Banking', 60),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'risk-management', 'Risk Management', 70),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'actuarial', 'Actuarial', 80),
  ((SELECT id FROM job_fields WHERE code = 'finance-and-accounting'), 'other-finance-and-accounting', 'Other Finance & Accounting', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('human-resources', 'Human Resources', 90);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'recruitment-and-talent-acquisition', 'Recruitment & Talent Acquisition', 0),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'hr-business-partner', 'HR Business Partner', 10),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'compensation-and-benefits', 'Compensation & Benefits', 20),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'learning-and-development', 'Learning & Development', 30),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'payroll', 'Payroll', 40),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'employee-relations', 'Employee Relations', 50),
  ((SELECT id FROM job_fields WHERE code = 'human-resources'), 'other-human-resources', 'Other Human Resources', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('operations-and-supply-chain', 'Operations & Supply Chain', 100);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'operations-management', 'Operations Management', 0),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'supply-chain-planning', 'Supply Chain Planning', 10),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'procurement-and-purchasing', 'Procurement & Purchasing', 20),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'logistics-and-warehousing', 'Logistics & Warehousing', 30),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'production-and-manufacturing', 'Production & Manufacturing', 40),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'quality-control-and-assurance', 'Quality Control & Assurance', 50),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'maintenance', 'Maintenance', 60),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'health-safety-and-environment-hse', 'Health, Safety & Environment (HSE)', 70),
  ((SELECT id FROM job_fields WHERE code = 'operations-and-supply-chain'), 'other-operations-and-supply-chain', 'Other Operations & Supply Chain', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('business-strategy-and-consulting', 'Business, Strategy & Consulting', 110);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'business-analysis', 'Business Analysis', 0),
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'management-consulting', 'Management Consulting', 10),
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'strategy', 'Strategy', 20),
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'administration-and-office-management', 'Administration & Office Management', 30),
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'executive-assistance', 'Executive Assistance', 40),
  ((SELECT id FROM job_fields WHERE code = 'business-strategy-and-consulting'), 'other-business-strategy-and-consulting', 'Other Business, Strategy & Consulting', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('customer-service-and-support', 'Customer Service & Support', 120);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'customer-service-and-support'), 'customer-support', 'Customer Support', 0),
  ((SELECT id FROM job_fields WHERE code = 'customer-service-and-support'), 'customer-success', 'Customer Success', 10),
  ((SELECT id FROM job_fields WHERE code = 'customer-service-and-support'), 'call-center', 'Call Center', 20),
  ((SELECT id FROM job_fields WHERE code = 'customer-service-and-support'), 'technical-support', 'Technical Support', 30),
  ((SELECT id FROM job_fields WHERE code = 'customer-service-and-support'), 'other-customer-service-and-support', 'Other Customer Service & Support', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('healthcare-and-medical', 'Healthcare & Medical', 130);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'physician', 'Physician', 0),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'nursing', 'Nursing', 10),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'pharmacy', 'Pharmacy', 20),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'dentistry', 'Dentistry', 30),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'laboratory-and-diagnostics', 'Laboratory & Diagnostics', 40),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'physiotherapy-and-rehabilitation', 'Physiotherapy & Rehabilitation', 50),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'medical-sales-and-representation', 'Medical Sales & Representation', 60),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'healthcare-administration', 'Healthcare Administration', 70),
  ((SELECT id FROM job_fields WHERE code = 'healthcare-and-medical'), 'other-healthcare-and-medical', 'Other Healthcare & Medical', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('science-and-research', 'Science & Research', 140);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'research-and-development', 'Research & Development', 0),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'chemistry', 'Chemistry', 10),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'biology-and-life-sciences', 'Biology & Life Sciences', 20),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'physics', 'Physics', 30),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'clinical-research', 'Clinical Research', 40),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'food-science', 'Food Science', 50),
  ((SELECT id FROM job_fields WHERE code = 'science-and-research'), 'other-science-and-research', 'Other Science & Research', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('legal-and-compliance', 'Legal & Compliance', 150);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'corporate-law', 'Corporate Law', 0),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'litigation', 'Litigation', 10),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'legal-counsel', 'Legal Counsel', 20),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'compliance', 'Compliance', 30),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'contracts', 'Contracts', 40),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'intellectual-property', 'Intellectual Property', 50),
  ((SELECT id FROM job_fields WHERE code = 'legal-and-compliance'), 'other-legal-and-compliance', 'Other Legal & Compliance', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('education-and-training', 'Education & Training', 160);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'teaching', 'Teaching', 0),
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'academic-and-university', 'Academic & University', 10),
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'corporate-training', 'Corporate Training', 20),
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'instructional-design', 'Instructional Design', 30),
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'education-administration', 'Education Administration', 40),
  ((SELECT id FROM job_fields WHERE code = 'education-and-training'), 'other-education-and-training', 'Other Education & Training', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('media-content-and-languages', 'Media, Content & Languages', 170);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'journalism', 'Journalism', 0),
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'copywriting-and-editing', 'Copywriting & Editing', 10),
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'translation-and-interpretation', 'Translation & Interpretation', 20),
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'tv-and-film-production', 'TV & Film Production', 30),
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'publishing', 'Publishing', 40),
  ((SELECT id FROM job_fields WHERE code = 'media-content-and-languages'), 'other-media-content-and-languages', 'Other Media, Content & Languages', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('hospitality-and-tourism', 'Hospitality & Tourism', 180);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'hospitality-and-tourism'), 'hotel-management', 'Hotel Management', 0),
  ((SELECT id FROM job_fields WHERE code = 'hospitality-and-tourism'), 'food-and-beverage', 'Food & Beverage', 10),
  ((SELECT id FROM job_fields WHERE code = 'hospitality-and-tourism'), 'travel-and-tourism', 'Travel & Tourism', 20),
  ((SELECT id FROM job_fields WHERE code = 'hospitality-and-tourism'), 'event-management', 'Event Management', 30),
  ((SELECT id FROM job_fields WHERE code = 'hospitality-and-tourism'), 'other-hospitality-and-tourism', 'Other Hospitality & Tourism', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('skilled-trades-and-technicians', 'Skilled Trades & Technicians', 190);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'electrician', 'Electrician', 0),
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'mechanic', 'Mechanic', 10),
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'technician', 'Technician', 20),
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'welding-and-fabrication', 'Welding & Fabrication', 30),
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'driving-and-fleet', 'Driving & Fleet', 40),
  ((SELECT id FROM job_fields WHERE code = 'skilled-trades-and-technicians'), 'other-skilled-trades-and-technicians', 'Other Skilled Trades & Technicians', 999);
INSERT INTO job_fields (code, name, sort) VALUES ('other', 'Other', 200);
INSERT INTO job_specializations (field_id, code, name, sort) VALUES
  ((SELECT id FROM job_fields WHERE code = 'other'), 'other', 'Other', 999);
INSERT INTO industries (code, name, sort) VALUES
  ('software-and-internet', 'Software & Internet', 0),
  ('telecommunications', 'Telecommunications', 10),
  ('banking-and-financial-services', 'Banking & Financial Services', 20),
  ('insurance', 'Insurance', 30),
  ('consulting-and-professional-services', 'Consulting & Professional Services', 40),
  ('automotive', 'Automotive', 50),
  ('aerospace-and-defense', 'Aerospace & Defense', 60),
  ('oil-and-gas', 'Oil & Gas', 70),
  ('energy-and-utilities', 'Energy & Utilities', 80),
  ('construction-and-real-estate', 'Construction & Real Estate', 90),
  ('engineering-services', 'Engineering Services', 100),
  ('manufacturing-and-industrial', 'Manufacturing & Industrial', 110),
  ('chemicals', 'Chemicals', 120),
  ('pharmaceuticals-and-biotech', 'Pharmaceuticals & Biotech', 130),
  ('healthcare-and-hospitals', 'Healthcare & Hospitals', 140),
  ('consumer-goods-fmcg', 'Consumer Goods (FMCG)', 150),
  ('retail-and-e-commerce', 'Retail & E-commerce', 160),
  ('logistics-and-transportation', 'Logistics & Transportation', 170),
  ('education', 'Education', 180),
  ('government-and-public-sector', 'Government & Public Sector', 190),
  ('media-and-entertainment', 'Media & Entertainment', 200),
  ('hospitality-and-travel', 'Hospitality & Travel', 210),
  ('food-and-agriculture', 'Food & Agriculture', 220),
  ('electronics-and-semiconductors', 'Electronics & Semiconductors', 230),
  ('mining-and-metals', 'Mining & Metals', 240),
  ('non-profit-and-ngos', 'Non-profit & NGOs', 250),
  ('other', 'Other', 999);

-- ---------------------------------------------------------------- opportunities
CREATE TABLE opportunity_skills (
    opportunity_id BIGINT NOT NULL REFERENCES opportunities(id),
    skill_id       BIGINT NOT NULL REFERENCES skills(id),
    PRIMARY KEY (opportunity_id, skill_id)
);
CREATE INDEX idx_opportunity_skills_skill ON opportunity_skills(skill_id);

ALTER TABLE opportunities ADD COLUMN specialization_id BIGINT REFERENCES job_specializations(id);
ALTER TABLE opportunities ADD COLUMN field_id BIGINT REFERENCES job_fields(id);
ALTER TABLE opportunities ADD COLUMN industry_id BIGINT REFERENCES industries(id);
ALTER TABLE companies ADD COLUMN industry_id BIGINT REFERENCES industries(id);

-- the old tech-only values map onto the new specializations
CREATE TEMP TABLE old_roles (role VARCHAR(64), spec VARCHAR(80), field VARCHAR(64));
INSERT INTO old_roles VALUES
  ('SOFTWARE_ENGINEER', 'software-engineering', NULL), ('SOFTWARE', 'software-engineering', NULL),
  ('BACKEND', 'backend-development', NULL), ('FRONTEND', 'frontend-development', NULL),
  ('MOBILE', 'mobile-development', NULL), ('DEVOPS', 'devops-and-cloud', NULL), ('QA', 'qa-and-testing', NULL),
  ('DATA', 'data-analysis', 'data-and-ai'), ('PRODUCT', 'product-management', NULL),
  ('DESIGN', 'ui-ux-design', 'design-and-creative'), ('MARKETING', 'other-marketing-and-communications', 'marketing-and-communications'),
  ('SALES', 'other-sales-and-business-development', 'sales-and-business-development'),
  ('FINANCE', 'other-finance-and-accounting', 'finance-and-accounting'),
  ('HR', 'other-human-resources', 'human-resources'), ('OTHER', 'other', 'other');

UPDATE opportunities o SET specialization_id = (
    SELECT s.id FROM job_specializations s JOIN old_roles r ON r.spec = s.code WHERE r.role = o.role_category);
UPDATE opportunities SET specialization_id = (SELECT id FROM job_specializations WHERE code = 'other')
    WHERE specialization_id IS NULL;
UPDATE opportunities o SET field_id = (SELECT s.field_id FROM job_specializations s WHERE s.id = o.specialization_id);
ALTER TABLE opportunities ALTER COLUMN specialization_id SET NOT NULL;
ALTER TABLE opportunities ALTER COLUMN field_id SET NOT NULL;
DROP INDEX IF EXISTS idx_opp_search;
ALTER TABLE opportunities DROP COLUMN role_category;
CREATE INDEX idx_opp_search ON opportunities(status, field_id, specialization_id, industry_id, company_id);

-- ---------------------------------------------------------------- job alerts
ALTER TABLE candidate_interests ADD COLUMN field_id BIGINT REFERENCES job_fields(id);
ALTER TABLE candidate_interests ADD COLUMN specialization_id BIGINT REFERENCES job_specializations(id);
ALTER TABLE candidate_interests ADD COLUMN industry_id BIGINT REFERENCES industries(id);
-- broad old values (DATA, MARKETING, ...) become an alert on the whole field; tech sub-roles on the specialization
UPDATE candidate_interests i SET field_id = (SELECT f.id FROM job_fields f JOIN old_roles r ON r.field = f.code
                                             WHERE r.role = i.role_category)
    WHERE i.role_category IN (SELECT role FROM old_roles WHERE field IS NOT NULL);
UPDATE candidate_interests i SET specialization_id = (SELECT s.id FROM job_specializations s JOIN old_roles r ON r.spec = s.code
                                                     WHERE r.role = i.role_category),
                                 field_id = (SELECT s.field_id FROM job_specializations s JOIN old_roles r ON r.spec = s.code
                                             WHERE r.role = i.role_category)
    WHERE i.role_category IN (SELECT role FROM old_roles WHERE field IS NULL);
DROP INDEX IF EXISTS idx_interests_role;
ALTER TABLE candidate_interests DROP COLUMN role_category;
CREATE INDEX idx_interests_field ON candidate_interests(field_id, specialization_id);
DROP TABLE old_roles;
