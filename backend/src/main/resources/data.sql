INSERT IGNORE INTO department (code, name) VALUES
    ('MCA', 'Master of Computer Applications'),
    ('MMS', 'Master of Management Studies');

INSERT IGNORE INTO academic_year (code, name) VALUES
    ('FY', 'First Year'),
    ('SY', 'Second Year');

INSERT IGNORE INTO division (department_id, academic_year_id, name, display_name, student_strength)
SELECT d.id, y.id, v.name, v.display_name, v.strength
FROM department d
CROSS JOIN academic_year y
JOIN (
    SELECT 'MCA' AS dept, 'FY' AS yr, 'A' AS name, 'MCA FY A' AS display_name, 60 AS strength
    UNION ALL SELECT 'MCA', 'FY', 'B', 'MCA FY B', 60
    UNION ALL SELECT 'MCA', 'SY', 'A', 'MCA SY A', 60
    UNION ALL SELECT 'MCA', 'SY', 'B', 'MCA SY B', 60
    UNION ALL SELECT 'MMS', 'FY', 'A', 'MMS FY A', 60
    UNION ALL SELECT 'MMS', 'FY', 'B', 'MMS FY B', 60
    UNION ALL SELECT 'MMS', 'FY', 'C', 'MMS FY C', 60
    UNION ALL SELECT 'MMS', 'SY', 'A', 'MMS SY A', 60
    UNION ALL SELECT 'MMS', 'SY', 'B', 'MMS SY B', 60
    UNION ALL SELECT 'MMS', 'SY', 'C', 'MMS SY C', 60
) v ON v.dept = d.code AND v.yr = y.code;

INSERT IGNORE INTO division_batch (division_id, name, batch_strength)
SELECT dv.id, b.batch_name, b.strength
FROM division dv
JOIN (
    SELECT 'MCA FY A' AS division_name, 'B1' AS batch_name, 30 AS strength
    UNION ALL SELECT 'MCA FY A', 'B2', 30
    UNION ALL SELECT 'MCA FY B', 'B3', 30
    UNION ALL SELECT 'MCA FY B', 'B4', 30
    UNION ALL SELECT 'MCA SY A', 'B1', 30
    UNION ALL SELECT 'MCA SY A', 'B2', 30
    UNION ALL SELECT 'MCA SY B', 'B3', 30
    UNION ALL SELECT 'MCA SY B', 'B4', 30
) b ON b.division_name = dv.display_name;