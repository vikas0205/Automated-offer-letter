ALTER TABLE offer_letters
    ADD COLUMN IF NOT EXISTS employee_code VARCHAR(40);

UPDATE company_settings
SET employee_prefix = 'NC-OFF',
    updated_at = CURRENT_TIMESTAMP
WHERE employee_prefix = 'NEX-EMP';
