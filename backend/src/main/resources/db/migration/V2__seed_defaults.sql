-- NexaCraft HR Suite - Seed Roles, Permissions, Departments, Designations, Compensation, Templates & Settings

-- 1. Roles (8 required roles)
INSERT INTO roles (code, name, description) VALUES
('SUPER_ADMIN', 'Super Administrator', 'Complete system access across all departments, users, templates, compensation, approvals, and reports.'),
('HR_ADMIN', 'HR Administrator', 'Manage recruitment, candidates, offer letter drafts, and approved workflow actions across departments.'),
('TECHNICAL_HR', 'Technical HR', 'Manage Technical department recruitment, candidates, and draft offer letters.'),
('FREELANCE_HR_MANAGER', 'Freelance HR Manager', 'Manage Freelance HR department recruitment, team leaders, candidates, and draft offer letters.'),
('TELECALLER_HR', 'Telecaller HR', 'Manage Telecaller / Non-Technical department recruitment, candidates, and draft offer letters.'),
('HR_STAFF', 'HR Staff', 'Support candidate registration, document uploads, and draft preparation.'),
('APPROVER', 'Offer Approver', 'Review pending offer letters, approve or reject documents, and provide approval comments.'),
('VIEWER', 'Viewer', 'Read-only access to permitted HR records and dashboards.');

-- 2. Permissions
INSERT INTO permissions (code, name, module, description) VALUES
('DASHBOARD_VIEW', 'View Dashboard', 'DASHBOARD', 'View HR dashboard metrics and analytics'),
('DEPARTMENT_VIEW', 'View Departments', 'DEPARTMENTS', 'View department workspaces'),
('DEPARTMENT_MANAGE', 'Manage Departments', 'DEPARTMENTS', 'Create and edit departments and designations'),
('CANDIDATE_VIEW', 'View Candidates', 'CANDIDATES', 'View candidate profiles and records'),
('CANDIDATE_MANAGE', 'Manage Candidates', 'CANDIDATES', 'Register, edit, archive candidates and upload documents'),
('OFFER_VIEW', 'View Offer Letters', 'OFFERS', 'View offer letters and version history'),
('OFFER_DRAFT', 'Draft Offer Letters', 'OFFERS', 'Create, edit, preview, and submit offer letters for approval'),
('OFFER_APPROVE', 'Approve or Reject Offers', 'OFFERS', 'Approve or reject pending offer letters'),
('OFFER_ISSUE', 'Issue Official Offers', 'OFFERS', 'Generate final official PDF/DOCX and issue offer letters'),
('OFFER_ACCEPTANCE', 'Track Acceptance & Onboarding', 'OFFERS', 'Record candidate acceptance, signed copy, and onboarding'),
('TEMPLATE_MANAGE', 'Manage Templates & Terms', 'TEMPLATES', 'Create, edit, duplicate, archive templates, clauses and responsibilities'),
('COMPENSATION_VIEW', 'View Compensation', 'COMPENSATION', 'View compensation structures and slabs'),
('COMPENSATION_MANAGE', 'Manage Compensation', 'COMPENSATION', 'Create and edit compensation structures, slabs and rules'),
('EMPLOYEE_VIEW', 'View Employees', 'EMPLOYEES', 'View employee and freelancer directory'),
('EMPLOYEE_MANAGE', 'Manage Employees', 'EMPLOYEES', 'Convert accepted offers and update employee statuses'),
('REPORT_VIEW', 'View & Export Reports', 'REPORTS', 'Generate and export PDF/Excel/CSV HR reports'),
('USER_MANAGE', 'Manage Users & Roles', 'USERS', 'Create, activate/deactivate users and assign roles'),
('SETTINGS_MANAGE', 'Manage Company Settings', 'SETTINGS', 'Configure NexaCraft branding, letterhead, signatory and SMTP'),
('AUDIT_VIEW', 'View Audit Logs', 'AUDIT', 'View system audit logs and login history');

-- Role -> Permission mappings
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'SUPER_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'DEPARTMENT_VIEW', 'DEPARTMENT_MANAGE', 'CANDIDATE_VIEW', 'CANDIDATE_MANAGE',
    'OFFER_VIEW', 'OFFER_DRAFT', 'OFFER_APPROVE', 'OFFER_ISSUE', 'OFFER_ACCEPTANCE',
    'TEMPLATE_MANAGE', 'COMPENSATION_VIEW', 'COMPENSATION_MANAGE', 'EMPLOYEE_VIEW', 'EMPLOYEE_MANAGE', 'REPORT_VIEW'
) WHERE r.code = 'HR_ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'DEPARTMENT_VIEW', 'CANDIDATE_VIEW', 'CANDIDATE_MANAGE',
    'OFFER_VIEW', 'OFFER_DRAFT', 'OFFER_ACCEPTANCE', 'COMPENSATION_VIEW', 'EMPLOYEE_VIEW', 'REPORT_VIEW'
) WHERE r.code IN ('TECHNICAL_HR', 'FREELANCE_HR_MANAGER', 'TELECALLER_HR');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'DEPARTMENT_VIEW', 'CANDIDATE_VIEW', 'CANDIDATE_MANAGE',
    'OFFER_VIEW', 'OFFER_DRAFT', 'COMPENSATION_VIEW', 'EMPLOYEE_VIEW'
) WHERE r.code = 'HR_STAFF';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'DEPARTMENT_VIEW', 'CANDIDATE_VIEW', 'OFFER_VIEW', 'OFFER_APPROVE', 'COMPENSATION_VIEW', 'REPORT_VIEW'
) WHERE r.code = 'APPROVER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN (
    'DASHBOARD_VIEW', 'DEPARTMENT_VIEW', 'CANDIDATE_VIEW', 'OFFER_VIEW', 'COMPENSATION_VIEW', 'EMPLOYEE_VIEW', 'REPORT_VIEW'
) WHERE r.code = 'VIEWER';

-- 3. Default Company Settings
INSERT INTO company_settings (
    company_name, address, official_email, contact_number, website,
    letterhead_title, letterhead_subtitle,
    authorized_signatory_name, authorized_signatory_designation,
    document_footer,
    tech_offer_prefix, hr_offer_prefix, telecaller_offer_prefix, candidate_prefix, employee_prefix
) VALUES (
    'NexaCraft Private Limited',
    'NexaCraft Corporate Office, Bengaluru, Karnataka, India',
    'nexacraft.hr@gmail.com',
    '+91 80 0000 0000',
    'https://www.nexacraft.com',
    'NEXACRAFT PRIVATE LIMITED',
    'Human Resources & Talent Management Division',
    'Authorized Signatory',
    'Head of Human Resources',
    'NexaCraft Private Limited | Confidential HR Document | Official Email: nexacraft.hr@gmail.com',
    'NC-TECH', 'NC-HR', 'NC-TEL', 'NEX', 'NEX-EMP'
);

-- 4. Three Core Departments
INSERT INTO departments (code, name, description, theme_color, default_work_mode, default_working_days, default_working_hours, default_notice_period_days) VALUES
('TECHNICAL', 'Technical Department', 'Software Engineering, Full Stack, AI/ML, Backend, Frontend, and Internship recruitment and offer management.', 'blue', 'Hybrid / Work From Office', '5 Days (Monday - Friday)', '9:30 AM - 6:30 PM IST', 30),
('FREELANCE_HR', 'Freelance HR Department', 'Freelance HR Recruiters, Team Leaders, and Talent Acquisition Managers on commission & performance-based models.', 'purple', '100% Work From Home', '5-6 Days per Week', 'Flexible / Daily Reporting', 15),
('TELECALLER', 'Telecaller / Non-Technical Department', 'Telecaller Sales, Lead Generation, Customer Support, and Business Development roles with conversion-based or hybrid compensation.', 'green', 'Work From Home', '6 Days per Week', '5:00 PM - 9:00 PM IST', 15);

-- 5. Designations per Department
INSERT INTO designations (department_id, code, name, default_employment_type, is_custom)
SELECT d.id, 'TECH_SW_DEV', 'Software Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_JAVA_DEV', 'Java Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_JAVA_FS', 'Java Full Stack Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_BACKEND', 'Backend Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_FRONTEND', 'Frontend Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_MERN', 'MERN Stack Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_AIML', 'AI/ML Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_AI_SW', 'AI Software Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_WEB', 'Web Developer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_SE', 'Software Engineer', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_INTERN', 'Technical Intern', 'Internship', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_TRAINEE', 'Trainee Software Developer', 'Trainee', FALSE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, 'TECH_CUSTOM', 'Custom Designation', 'Full-Time', TRUE FROM departments d WHERE d.code = 'TECHNICAL';

INSERT INTO designations (department_id, code, name, default_employment_type, is_custom)
SELECT d.id, 'HR_FREELANCE_REC', 'Freelance HR Recruiter', 'Freelance', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_FREELANCE_TL', 'Freelance HR Team Leader', 'Freelance', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_EXEC', 'HR Executive', 'Contract', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_RECRUITER', 'HR Recruiter', 'Performance-Based', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_REC_COORD', 'Recruitment Coordinator', 'Contract', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_TEAM_MGR', 'HR Team Manager', 'Commission-Based', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_TA_EXEC', 'Talent Acquisition Executive', 'Performance-Based', FALSE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, 'HR_CUSTOM', 'Custom Designation', 'Freelance', TRUE FROM departments d WHERE d.code = 'FREELANCE_HR';

INSERT INTO designations (department_id, code, name, default_employment_type, is_custom)
SELECT d.id, 'TEL_SALES', 'Telecaller – Sales', 'Performance-Based', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_EXEC', 'Telecaller Executive', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_CS_EXEC', 'Customer Support Executive', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_LEAD_GEN', 'Lead Generation Executive', 'Performance-Based', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_SALES_EXEC', 'Sales Executive', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_BDE', 'Business Development Executive', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_CRE', 'Customer Relationship Executive', 'Full-Time', FALSE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, 'TEL_CUSTOM', 'Custom Designation', 'Performance-Based', TRUE FROM departments d WHERE d.code = 'TELECALLER';

-- 6. Default Compensation Structures
INSERT INTO compensation_structures (
    code, name, department_id, designation_id, compensation_type, currency,
    monthly_salary, annual_ctc, payment_frequency, eligibility_rules, verification_criteria, exclusions, payment_conditions
) VALUES (
    'COMP_TECH_FULLTIME',
    'Technical Full-Time Standard Package',
    (SELECT id FROM departments WHERE code = 'TECHNICAL'),
    (SELECT id FROM designations WHERE code = 'TECH_AI_SW'),
    'ANNUAL_CTC', 'INR', 45000.00, 540000.00, 'MONTHLY',
    'Subject to standard attendance, sprint delivery, and statutory deductions if applicable.',
    'Verified payroll attendance and manager timesheet sign-off.',
    'Unapproved leave deductions as per company leave policy.',
    'Paid monthly on or before the 7th working day of the following month via bank transfer.'
);

INSERT INTO compensation_structures (
    code, name, department_id, designation_id, compensation_type, currency,
    monthly_stipend, payment_frequency, eligibility_rules, verification_criteria, exclusions, payment_conditions
) VALUES (
    'COMP_TECH_INTERN',
    'Technical Internship / Trainee Stipend',
    (SELECT id FROM departments WHERE code = 'TECHNICAL'),
    (SELECT id FROM designations WHERE code = 'TECH_INTERN'),
    'MONTHLY_STIPEND', 'INR', 12000.00, 'MONTHLY',
    'Applicable during active internship / training duration.',
    'Weekly mentor evaluation and task completion tracking.',
    'Unauthorized absences.',
    'This engagement provides a fixed monthly stipend and does not imply permanent payroll benefits until conversion.'
);

INSERT INTO compensation_structures (
    code, name, department_id, designation_id, compensation_type, currency,
    commission_percentage, incentive_details, payment_frequency,
    eligibility_rules, verification_criteria, exclusions, payment_conditions
) VALUES (
    'COMP_FREELANCE_HR_TL',
    'Freelance HR Team Leader 12% Commission Structure',
    (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
    (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'),
    'COMMISSION_BASED', 'INR', 12.00,
    'Formula: Eligible Total Team Sales x Commission Percentage = Team Leader Commission (default 12%, configurable).',
    'MONTHLY',
    'Team Leader must maintain active team coordination (reference team size: 10 members) and daily reporting compliance.',
    'Only management-verified, realized product sales generated by the assigned team qualify for payout.',
    'Cancelled, refunded, fraudulent, duplicate, and unverified transactions are strictly excluded.',
    'This freelance engagement is 100% commission/performance-based and does not automatically provide a guaranteed monthly salary or statutory employee benefits unless explicitly configured and agreed.'
);

INSERT INTO compensation_structures (
    code, name, department_id, designation_id, compensation_type, currency,
    conversion_calculation_method, payment_frequency,
    eligibility_rules, verification_criteria, exclusions, payment_conditions
) VALUES (
    'COMP_TELECALLER_SALES',
    'Telecaller Sales Conversion Slab Structure',
    (SELECT id FROM departments WHERE code = 'TELECALLER'),
    (SELECT id FROM designations WHERE code = 'TEL_SALES'),
    'CONVERSION_BASED', 'INR',
    'FINAL_SLAB_RATE_ALL', 'MONTHLY',
    '100% Performance-Based Earnings. Fixed Monthly Salary: Not Applicable under the reference arrangement.',
    'Only successful, fully realized, management-verified conversions attributed to the telecaller ID qualify.',
    'Cancelled orders, customer refunds, chargebacks, duplicate leads, and unverified conversions are excluded.',
    'Calculated using the selected slab method (Final Slab Rate Applied to All Eligible Conversions by default, or Progressive Slab-Wise if configured).'
);

INSERT INTO compensation_slabs (compensation_structure_id, slab_order, min_units, max_units, rate_per_unit, fixed_bonus, label)
SELECT cs.id, 1, 1, 10, 300.00, 0, '1-10 Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES'
UNION ALL SELECT cs.id, 2, 11, 20, 400.00, 0, '11-20 Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES'
UNION ALL SELECT cs.id, 3, 21, 30, 500.00, 0, '21-30 Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES'
UNION ALL SELECT cs.id, 4, 31, 40, 600.00, 0, '31-40 Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES'
UNION ALL SELECT cs.id, 5, 41, 50, 700.00, 0, '41-50 Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES'
UNION ALL SELECT cs.id, 6, 51, CAST(NULL AS INTEGER), 800.00, 0, '51 and above Conversions' FROM compensation_structures cs WHERE cs.code = 'COMP_TELECALLER_SALES';

-- 7. Default Job Responsibilities
INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AI_SW'), 'AI & Software Development', 'Design, develop, test, and deploy scalable AI-enabled software applications and backend services.', 1, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AI_SW'), 'Model & API Integration', 'Integrate machine learning models, LLM pipelines, and REST APIs into production web applications.', 2, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AI_SW'), 'Dataset Preparation & Evaluation', 'Prepare, clean, and process datasets while evaluating model performance and software reliability.', 3, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AI_SW'), 'Code Quality & Documentation', 'Follow NexaCraft coding standards, write automated tests, participate in code reviews, and document technical activities.', 4, TRUE FROM departments d WHERE d.code = 'TECHNICAL';

INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_JAVA_DEV'), 'Java & Spring Boot Development', 'Develop and maintain enterprise Java applications using Spring Boot and modern frameworks.', 1, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_JAVA_DEV'), 'REST API Engineering', 'Design, document, and integrate secure RESTful APIs and microservices.', 2, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_JAVA_DEV'), 'Database Integration', 'Work with relational databases (PostgreSQL/SQL), schema migrations, and query optimization.', 3, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_JAVA_DEV'), 'Testing & Standards', 'Participate in unit/integration testing, debugging, and adhere to NexaCraft coding standards.', 4, TRUE FROM departments d WHERE d.code = 'TECHNICAL';

INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AIML'), 'Machine Learning Engineering', 'Develop machine learning solutions aligned with NexaCraft product objectives.', 1, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AIML'), 'Data Pipeline Preparation', 'Prepare, validate, and process structured and unstructured datasets.', 2, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AIML'), 'Model Training & Evaluation', 'Build, tune, and benchmark ML models using reproducible evaluation metrics.', 3, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TECH_AIML'), 'Production Integration', 'Integrate AI/ML solutions into production applications and document development activities.', 4, TRUE FROM departments d WHERE d.code = 'TECHNICAL';

INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, CAST(NULL AS BIGINT), 'Application Development', 'Design, implement, and maintain clean, modular, and scalable software components.', 1, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, CAST(NULL AS BIGINT), 'API & Database Work', 'Build and integrate backend/frontend modules and ensure reliable data persistence.', 2, TRUE FROM departments d WHERE d.code = 'TECHNICAL'
UNION ALL SELECT d.id, CAST(NULL AS BIGINT), 'Quality & Collaboration', 'Participate in testing, debugging, sprint reviews, and maintain technical documentation.', 3, TRUE FROM departments d WHERE d.code = 'TECHNICAL';

INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'), 'Team Recruitment and Formation', 'Recruit suitable team members, contact potential candidates, explain responsibilities and payment structure, and coordinate candidate registration (reference target team size: 10 members).', 1, TRUE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'), 'Team Management and Coordination', 'Manage assigned team members, monitor recruitment progress, track team performance, and maintain individual and team records.', 2, TRUE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'), 'Product Sales Monitoring', 'Monitor eligible product sales generated by the team and ensure accurate tracking for verification.', 3, TRUE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'), 'Technical and Operational Coordination', 'Coordinate technical and operational issues between team members and NexaCraft management.', 4, TRUE FROM departments d WHERE d.code = 'FREELANCE_HR'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'), 'Daily Reporting & Communication', 'Submit daily progress reports per configured schedule and communicate important updates to management promptly.', 5, TRUE FROM departments d WHERE d.code = 'FREELANCE_HR';

INSERT INTO job_responsibilities (department_id, designation_id, title, description, sort_order, is_default)
SELECT d.id, (SELECT id FROM designations WHERE code = 'TEL_SALES'), 'Customer Outreach', 'Contact prospective customers through approved calling and communication channels.', 1, TRUE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TEL_SALES'), 'Product Presentation', 'Clearly explain NexaCraft software products and services and understand customer requirements.', 2, TRUE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TEL_SALES'), 'Lead Generation & Follow-ups', 'Generate sales leads, follow up with interested prospects, and schedule product demonstrations or appointments.', 3, TRUE FROM departments d WHERE d.code = 'TELECALLER'
UNION ALL SELECT d.id, (SELECT id FROM designations WHERE code = 'TEL_SALES'), 'Conversion & Reporting', 'Maintain accurate call and lead records, work toward assigned conversion targets, and submit daily sales activity reports.', 4, TRUE FROM departments d WHERE d.code = 'TELECALLER';

-- 8. Reusable Terms & Conditions Clauses
INSERT INTO terms_clauses (code, section_key, section_title, department_id, content, sort_order, enabled, is_default) VALUES
('TERM_TECH_HOURS', 'WORKING_HOURS', 'Working Hours and Attendance', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'Standard working hours are {{workingHours}} across {{workingDays}} in {{workMode}} mode at {{workLocation}}. Regular attendance, sprint participation, and timely status updates are expected.', 4, TRUE, TRUE),
('TERM_TECH_POLICY', 'COMPANY_POLICIES', 'Company Policies and Code of Conduct', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'You shall abide by NexaCraft Private Limited policies, information security guidelines, and professional code of conduct as updated from time to time.', 5, TRUE, TRUE),
('TERM_TECH_CONF', 'CONFIDENTIALITY', 'Confidentiality and Data Protection', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'All source code, architectures, client data, proprietary tools, and business information accessed during your engagement are strictly confidential and remain the intellectual property of NexaCraft Private Limited.', 6, TRUE, TRUE),
('TERM_TECH_PROBATION', 'PROBATION', 'Probation and Performance Evaluation', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'Your appointment includes a probation period of {{probationPeriod}}, during which performance, code quality, and deliverables will be reviewed periodically.', 7, TRUE, TRUE),
('TERM_TECH_LEAVE', 'LEAVE_POLICY', 'Leave and Holidays', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'Leave entitlement and public holidays shall be governed by NexaCraft company policy applicable to your employment type ({{employmentType}}). Prior intimation to your reporting manager ({{reportingManager}}) is required.', 8, TRUE, TRUE),
('TERM_TECH_NOTICE', 'NOTICE_PERIOD', 'Notice Period and Separation', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'Either party may terminate the engagement by serving a notice period of {{noticePeriod}} in writing, subject to proper handover of code, assets, and documentation.', 9, TRUE, TRUE),
('TERM_TECH_DOCS', 'DOCUMENTS_REQUIRED', 'Documents Required', (SELECT id FROM departments WHERE code = 'TECHNICAL'),
 'Please submit self-attested copies of government photo ID, address proof, educational certificates, and prior employment/internship records on or before your joining date ({{joiningDate}}).', 10, TRUE, TRUE),

('TERM_HR_REPORTING', 'DAILY_REPORTING', 'Daily Reporting Schedule & Leave Notification', (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
 'You are required to submit daily recruitment and sales coordination reports as per the configured schedule. Planned leave or unavailability must be notified in advance via email to {{officialEmail}}.', 6, TRUE, TRUE),
('TERM_HR_STANDARDS', 'WORKING_STANDARDS', 'Working Requirements and Performance Expectations', (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
 'Work Mode: {{workMode}} | Working Days: {{workingDays}}. You are expected to maintain accurate candidate/team records, ethical communication, and consistent team performance monitoring.', 7, TRUE, TRUE),
('TERM_HR_CONF', 'CONFIDENTIALITY', 'Confidentiality and Data Protection', (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
 'Candidate contact records, client pricing, sales figures, and operational workflows are strictly confidential and may not be shared outside NexaCraft Private Limited.', 8, TRUE, TRUE),
('TERM_HR_NATURE', 'NATURE_OF_ENGAGEMENT', 'Nature of Engagement & Notice Period', (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
 'This is an independent freelance/performance-based engagement and does not automatically establish permanent salaried employment or statutory employee benefits unless explicitly agreed in writing. Notice period for resignation or termination is {{noticePeriod}}.', 9, TRUE, TRUE),

('TERM_TEL_REPORTING', 'DAILY_REPORTING', 'Daily Reporting and Performance', (SELECT id FROM departments WHERE code = 'TELECALLER'),
 'You shall maintain accurate call logs, lead status updates, and submit daily sales activity reports to your reporting authority ({{reportingAuthority}}) at the end of each shift ({{workingHours}}).', 5, TRUE, TRUE),
('TERM_TEL_TRAINING', 'TRAINING_REVIEW', 'Training and Performance Review', (SELECT id FROM departments WHERE code = 'TELECALLER'),
 'You will undergo product and script orientation during the initial engagement period. Ongoing engagement is reviewed based on call quality, adherence to approved scripts, and verified conversion performance.', 8, TRUE, TRUE),
('TERM_TEL_CONF', 'CONFIDENTIALITY', 'Confidentiality and Data Protection', (SELECT id FROM departments WHERE code = 'TELECALLER'),
 'Customer phone numbers, lead lists, CRM data, and internal sales scripts are proprietary to NexaCraft Private Limited and must not be copied, exported, or disclosed.', 7, TRUE, TRUE),
('TERM_TEL_NOTICE', 'NOTICE_PERIOD', 'Notice Period and Separation', (SELECT id FROM departments WHERE code = 'TELECALLER'),
 'Either party may end this engagement with a notice period of {{noticePeriod}} written notice and complete handover of assigned lead records.', 10, TRUE, TRUE);

-- 9. Three Default Offer Letter Templates
INSERT INTO offer_letter_templates (
    code, name, department_id, designation_id, employment_type,
    header_title, subject_template, intro_text, footer_text, default_compensation_id, current_version
) VALUES (
    'TPL_TECH_DEFAULT',
    'Technical Offer Letter (Default)',
    (SELECT id FROM departments WHERE code = 'TECHNICAL'),
    (SELECT id FROM designations WHERE code = 'TECH_AI_SW'),
    'Full-Time',
    'OFFER OF EMPLOYMENT',
    'Offer of Employment for the Position of {{designation}}',
    'Dear {{candidateName}}, following our recent discussions and evaluation, NexaCraft Private Limited is pleased to offer you the position of {{designation}} in the {{departmentName}}.',
    'Please review all terms carefully and return a signed acceptance copy on or before the validity date.',
    (SELECT id FROM compensation_structures WHERE code = 'COMP_TECH_FULLTIME'),
    1
);

INSERT INTO offer_letter_sections (template_id, section_key, section_title, content, sort_order, enabled, page_break_before)
SELECT t.id, 'EMPLOYMENT_DETAILS', '1. Employment Details', 'Position: {{designation}} | Department: {{departmentName}} | Employment Type: {{employmentType}} | Work Mode: {{workMode}} | Location: {{workLocation}} | Joining Date: {{joiningDate}} | Reporting Manager: {{reportingManager}}.', 1, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'COMPENSATION', '2. Salary and Compensation', '{{compensationSummary}}', 2, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'RESPONSIBILITIES', '3. Roles and Responsibilities', '{{responsibilitiesList}}', 3, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'WORKING_HOURS', '4. Working Hours and Attendance', 'Standard working schedule: {{workingDays}}, {{workingHours}}. Consistent attendance and timely sprint updates are required.', 4, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'COMPANY_POLICIES', '5. Company Policies and Code of Conduct', 'You are expected to adhere to NexaCraft Private Limited policies, workplace ethics, and security guidelines.', 5, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'CONFIDENTIALITY', '6. Confidentiality and Data Protection', 'All source code, designs, datasets, and proprietary business information remain confidential and the sole intellectual property of NexaCraft Private Limited.', 6, TRUE, TRUE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'PROBATION', '7. Probation and Performance Evaluation', 'Probation Period: {{probationPeriod}}. Performance evaluations will be conducted periodically based on deliverables and code quality.', 7, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'LEAVE_HOLIDAYS', '8. Leave and Holidays', 'Leaves and holidays are governed by NexaCraft HR policy applicable to {{employmentType}} engagements.', 8, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'NOTICE_PERIOD', '9. Notice Period and Separation', 'Notice Period: {{noticePeriod}}. Separation requires formal written notice and complete knowledge/asset handover.', 9, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'DOCUMENTS_REQUIRED', '10. Documents Required', 'Please provide government ID proof, address proof, academic certificates, and prior experience/internship letters upon joining.', 10, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL SELECT t.id, 'OFFER_ACCEPTANCE', '11. Offer Acceptance & Candidate Declaration', 'I, {{candidateName}}, have read, understood, and voluntarily accept the terms and conditions of this Offer of Employment with NexaCraft Private Limited.', 11, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT';

INSERT INTO offer_letter_templates (
    code, name, department_id, designation_id, employment_type,
    header_title, subject_template, intro_text, footer_text, default_compensation_id, current_version
) VALUES (
    'TPL_FREELANCE_HR_DEFAULT',
    'Freelance HR Appointment & Offer Letter (Default)',
    (SELECT id FROM departments WHERE code = 'FREELANCE_HR'),
    (SELECT id FROM designations WHERE code = 'HR_FREELANCE_TL'),
    'Freelance',
    'FREELANCE APPOINTMENT AND OFFER LETTER',
    'Freelance Appointment and Offer Letter for {{designation}}',
    'Dear {{candidateName}}, NexaCraft Private Limited is pleased to appoint you as {{designation}} under our {{departmentName}} on a freelance, performance-based arrangement.',
    'Official HR Communication Email: {{officialEmail}} | NexaCraft Private Limited.',
    (SELECT id FROM compensation_structures WHERE code = 'COMP_FREELANCE_HR_TL'),
    1
);

INSERT INTO offer_letter_sections (template_id, section_key, section_title, content, sort_order, enabled, page_break_before)
SELECT t.id, 'APPOINTMENT_DETAILS', '1. Appointment Details', 'Offer Letter ID: {{offerNumber}} | Candidate Registration ID: {{candidateCode}} | Role: {{designation}} | Employment Type: {{employmentType}} | Work Mode: {{workMode}} | Working Days: {{workingDays}} | Effective Date: {{joiningDate}} | Reporting Authority: {{reportingAuthority}}.', 1, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'JOB_OVERVIEW', '2. Job Overview', 'You will lead recruitment, team formation (reference team size: 10 members), coordination, and eligible product sales tracking within the Freelance HR Department.', 2, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'RESPONSIBILITIES', '3. Team Recruitment, Management, Sales Monitoring & Coordination', '{{responsibilitiesList}}', 3, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'DAILY_REPORTING', '4. Daily Reporting Schedule & Leave Notification Policy', 'Daily activity reports must be submitted on schedule. Planned unavailability or leave requests must be notified in advance via email to {{officialEmail}}.', 4, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'COMMISSION_STRUCTURE', '5. Commission and Performance-Based Payment Structure', '{{compensationSummary}}', 5, TRUE, TRUE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'WORKING_STANDARDS', '6. Working Requirements and Performance Expectations', 'Maintain high ethical standards, accurate individual and team records, and responsive coordination with management.', 6, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'CONFIDENTIALITY', '7. Confidentiality, Code of Conduct & Performance Review', 'All candidate databases, sales metrics, and company information are strictly confidential. Performance is reviewed periodically against team recruitment and verified sales metrics.', 7, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'NOTICE_TERMINATION', '8. Notice Period, Resignation and Termination', 'Notice Period: {{noticePeriod}}. Either party may terminate this freelance engagement with written notice. Fraudulent reporting or policy breach may result in immediate termination.', 8, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'NATURE_OF_ENGAGEMENT', '9. Nature of Engagement', 'This engagement is strictly a freelance / performance-based arrangement and does not automatically provide a guaranteed monthly salary or employee benefits unless explicitly configured and agreed in writing.', 9, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT'
UNION ALL SELECT t.id, 'CANDIDATE_DECLARATION', '10. Offer Acceptance & Candidate Declaration', 'I, {{candidateName}}, acknowledge the freelance nature of this appointment and accept the commission rules and terms stated above.', 10, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_FREELANCE_HR_DEFAULT';

INSERT INTO offer_letter_templates (
    code, name, department_id, designation_id, employment_type,
    header_title, subject_template, intro_text, footer_text, default_compensation_id, current_version
) VALUES (
    'TPL_TELECALLER_DEFAULT',
    'Telecaller / Non-Technical Offer Letter (Default)',
    (SELECT id FROM departments WHERE code = 'TELECALLER'),
    (SELECT id FROM designations WHERE code = 'TEL_SALES'),
    'Performance-Based',
    'OFFER LETTER',
    'Offer of Engagement for the Position of {{designation}}',
    'Dear {{candidateName}}, NexaCraft Private Limited is pleased to offer you the role of {{designation}} in the {{departmentName}}.',
    'All performance payouts are governed by verified conversion policies of NexaCraft Private Limited.',
    (SELECT id FROM compensation_structures WHERE code = 'COMP_TELECALLER_SALES'),
    1
);

INSERT INTO offer_letter_sections (template_id, section_key, section_title, content, sort_order, enabled, page_break_before)
SELECT t.id, 'EMPLOYMENT_DETAILS', '1. Engagement Details', 'Position: {{designation}} | Department: {{departmentName}} | Engagement Type: {{employmentType}} | Work Mode: {{workMode}} | Shift Hours: {{workingHours}} | Working Days: {{workingDays}} | Start Date: {{joiningDate}} | Reporting Authority: {{reportingAuthority}}.', 1, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'COMPENSATION', '2. Salary and Conversion Compensation Structure', '{{compensationSummary}}', 2, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'RESPONSIBILITIES', '3. Roles and Responsibilities', '{{responsibilitiesList}}', 3, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'WORKING_HOURS', '4. Working Hours, Attendance and Daily Reporting', 'Active shift participation ({{workingHours}}) and daily call/lead activity reports are mandatory.', 4, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'POLICIES_CONFIDENTIALITY', '5. Company Policies, Code of Conduct & Data Protection', 'Adhere to approved sales scripts and strictly protect customer contact details and CRM records.', 5, TRUE, TRUE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'TRAINING_REVIEW', '6. Training, Performance Review, Leave & Holidays', 'Initial product orientation is provided. Performance is reviewed against verified conversions and call quality. Leave requests require prior notification.', 6, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'NOTICE_PERIOD', '7. Notice Period, Separation & Documents Required', 'Notice Period: {{noticePeriod}}. Please submit identity and address proof before starting.', 7, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT'
UNION ALL SELECT t.id, 'OFFER_ACCEPTANCE', '8. Offer Acceptance & Candidate Declaration', 'I, {{candidateName}}, confirm my acceptance of this {{designation}} engagement and understand the compensation structure specified herein.', 8, TRUE, FALSE FROM offer_letter_templates t WHERE t.code = 'TPL_TELECALLER_DEFAULT';
