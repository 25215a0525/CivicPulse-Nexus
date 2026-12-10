INSERT INTO departments(name, officer_name)
VALUES ('Municipal Registry', 'Municipal Registry Officer')
ON CONFLICT (name) DO NOTHING;

INSERT INTO citizens(citizen_id, full_name, date_of_birth, gender, phone_number, email, address, ward_number, sample)
VALUES ('CTZ-2026-1001', 'Priya Sharma', '1994-08-19', 'Female', '+91 98111 22001',
        'priya.sharma@example.com', '18 Civil Lines, Ward 7', 7, TRUE)
ON CONFLICT (citizen_id) DO NOTHING;

INSERT INTO services(name, category, description, turnaround, icon)
VALUES ('Birth Certificate', 'Certificates', 'Apply for a certified copy of a birth record.', '5 working days', 'certificate')
ON CONFLICT (name) DO NOTHING;
