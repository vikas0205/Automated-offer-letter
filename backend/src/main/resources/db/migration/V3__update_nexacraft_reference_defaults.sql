-- Update NexaCraft Private Limited default branding & Technical Offer Letter template from official reference PDF

UPDATE company_settings
SET address = 'Nesavalar Colony Mukasipidaryur, Chennimalai, Tamil Nadu 638051',
    official_email = 'nexacraft.in@gmail.com',
    contact_number = '9384235799 | 6383331012',
    website = 'https://www.nexacraft.in',
    letterhead_title = 'NEXACRAFT',
    letterhead_subtitle = 'Web Development & Digital Solutions',
    authorized_signatory_name = 'Authorized Signatory',
    authorized_signatory_designation = 'HR Department | Email: nexacraft.hr@gmail.com',
    document_footer = 'IDEAS  /  WEBSITES  /  BRANDS  /  GROWTH',
    updated_at = CURRENT_TIMESTAMP
WHERE official_email = 'nexacraft.hr@gmail.com';

UPDATE offer_letter_templates
SET header_title = 'OFFER LETTER',
    subject_template = 'Offer of Employment for the Position of {{designation}}.',
    intro_text = 'Greetings from NexaCraft Private Limited' || CHR(10) || CHR(10) ||
                 'We are pleased to offer you the position of {{designation}} in the {{departmentName}} at NexaCraft Private Limited, subject to the terms and conditions mentioned in this letter.',
    footer_text = 'IDEAS  /  WEBSITES  /  BRANDS  /  GROWTH',
    current_version = current_version + 1,
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'TPL_TECH_DEFAULT';

DELETE FROM offer_letter_sections
WHERE template_id = (SELECT id FROM offer_letter_templates WHERE code = 'TPL_TECH_DEFAULT');

INSERT INTO offer_letter_sections (template_id, section_key, section_title, content, sort_order, enabled, page_break_before)
SELECT t.id, 'ROLES_RESPONSIBILITIES', '3. Roles and Responsibilities',
'You are expected to perform the duties and responsibilities associated with your designation, complete assigned tasks within agreed timelines, maintain professional standards, and collaborate effectively with your team.' || CHR(10) || '{{responsibilitiesList}}', 3, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'WORKING_HOURS', '4. Working Hours and Attendance',
'You must follow the working hours, attendance procedures, leave policies, reporting requirements, and other applicable rules established by the company.' || CHR(10) ||
'For remote or hybrid employees, regular communication, participation in scheduled meetings, and timely submission of assigned work are expected.', 4, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'COMPANY_POLICIES', '5. Company Policies and Code of Conduct',
'You must comply with all applicable company policies, including workplace conduct, attendance, leave, performance evaluation, information security, and communication guidelines.' || CHR(10) ||
'Any concerns or policy violations will be handled in accordance with company policy and applicable law.', 5, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'CONFIDENTIALITY', '6. Confidentiality and Data Protection',
'You must maintain the confidentiality of all company information, client details, business records, source code, passwords, internal documents, and other confidential materials obtained during your employment.' || CHR(10) ||
'You must not disclose or misuse confidential information without proper authorization. These obligations will continue after your employment ends, to the extent permitted by applicable law and any applicable agreement.', 6, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'PROBATION', '7. Probation and Performance Evaluation',
'Your probation period, if applicable, will be {{probationPeriod}} from your date of joining. Your performance, attendance, conduct, and work quality may be reviewed during this period in accordance with company policy.' || CHR(10) ||
'Confirmation of employment will be communicated in writing.', 7, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'LEAVE_HOLIDAYS', '8. Leave and Holidays',
'Leave entitlements, holidays, and leave approval procedures will be governed by company policy and applicable employment laws.' || CHR(10) ||
'All planned leave must be requested and approved through the prescribed process.', 8, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'NOTICE_PERIOD', '9. Notice Period and Separation',
'The notice period and other conditions relating to resignation, termination, or separation will be specified in your employment agreement or applicable company policy, subject to applicable law. Standard Notice Period: {{noticePeriod}}.', 9, TRUE, TRUE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'DOCUMENTS_REQUIRED', '10. Documents Required',
'Please submit the following documents, as applicable:' || CHR(10) ||
'• Updated resume' || CHR(10) ||
'• Government-issued identity proof' || CHR(10) ||
'• Educational certificates and mark sheets' || CHR(10) ||
'• Recent photograph' || CHR(10) ||
'• Bank account details for salary processing' || CHR(10) ||
'• Previous employment or experience documents, if applicable' || CHR(10) ||
'• Other documents reasonably required for verification and onboarding', 10, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT'
UNION ALL
SELECT t.id, 'ACCEPTANCE_OF_OFFER', '11. Acceptance of Offer',
'Please confirm your acceptance of this offer by signing and returning a copy of this letter on or before {{offerExpiryDate}}.' || CHR(10) ||
'This offer is subject to the accuracy of the information provided by you, satisfactory document verification where applicable, and completion of the required joining formalities.' || CHR(10) ||
'We welcome you to NexaCraft Private Limited and look forward to your contribution, professional growth, and success with our organization.' || CHR(10) ||
'We wish you all the best in your new role.' || CHR(10) ||
'Sincerely,', 11, TRUE, FALSE
FROM offer_letter_templates t WHERE t.code = 'TPL_TECH_DEFAULT';
