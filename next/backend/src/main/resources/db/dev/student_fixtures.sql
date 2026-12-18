INSERT INTO student_profiles (email, full_name, birth_year, phone_number)
VALUES ('student@example.test', 'Teststudent', 2001, ''),
       ('student-demo@example.test', 'Demostudent', 2001, '')
ON CONFLICT DO NOTHING;

INSERT INTO study_regions (name) VALUES ('Gävle (test)'), ('Bollnäs (test)')
ON CONFLICT DO NOTHING;

INSERT INTO municipalities (name) VALUES ('Gävle kommun (test)')
ON CONFLICT DO NOTHING;

INSERT INTO region_municipalities (region_id, municipality_id)
SELECT r.id, m.id FROM study_regions r CROSS JOIN municipalities m
WHERE r.name = 'Gävle (test)' AND m.name = 'Gävle kommun (test)'
ON CONFLICT DO NOTHING;

INSERT INTO units (name, municipality_id, description)
SELECT 'Testverksamhet ' || lpad(number::text, 2, '0'), m.id,
       'Påhittad verksamhet för test av VFU-val.'
FROM municipalities m CROSS JOIN generate_series(1, 11) AS number
WHERE m.name = 'Gävle kommun (test)'
AND NOT EXISTS (
    SELECT 1 FROM units u WHERE u.municipality_id = m.id
    AND u.name = 'Testverksamhet ' || lpad(number::text, 2, '0')
);

INSERT INTO places (unit_id)
SELECT u.id FROM units u JOIN municipalities m ON m.id = u.municipality_id
WHERE m.name = 'Gävle kommun (test)' AND u.name ~ '^Testverksamhet [0-9]{2}$'
AND NOT EXISTS (SELECT 1 FROM places p WHERE p.unit_id = u.id);
