-- Sample data. Replace the emails marked CHANGE with your own Google accounts.

INSERT INTO departments (name, capacity) VALUES
    ('Admin', 10),
    ('Faculty', 50);

INSERT INTO employees (first_name, last_name, email, title, department) VALUES
    ('Naboday', 'Mete', 'nabodaymete02@gmail.com', 'Academic Office', (SELECT department_id FROM departments WHERE name = 'Admin')),  -- CHANGE
    ('Meera', 'Rao', 'meera.rao@iiitb.ac.in', 'Professor', (SELECT department_id FROM departments WHERE name = 'Faculty')),
    ('Arjun', 'Nair', 'arjun.nair@iiitb.ac.in', 'Associate Professor', (SELECT department_id FROM departments WHERE name = 'Faculty')),
    ('Sneha', 'Iyer', 'sneha.iyer@iiitb.ac.in', 'Assistant Professor', (SELECT department_id FROM departments WHERE name = 'Faculty'));

INSERT INTO students (roll_number, first_name, last_name, email) VALUES
    ('MT2025001', 'Rahul', 'Sharma', 'nabodaymete@gmail.com'),  -- CHANGE
    ('MT2025002', 'Priya', 'Verma', 'priya.verma@iiitb.ac.in'),
    ('MT2025003', 'Karan', 'Mehta', 'karan.mehta@iiitb.ac.in');

INSERT INTO courses (course_code, name, description, year, term, faculty, credits, capacity) VALUES
    ('CS501', 'Algorithms', 'Design and analysis of algorithms', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'meera.rao@iiitb.ac.in'), 4, 60),
    ('CS502', 'Operating Systems', 'Processes, memory and file systems', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'arjun.nair@iiitb.ac.in'), 4, 60),
    ('CS503', 'Database Systems', 'Relational model, SQL and transactions', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'sneha.iyer@iiitb.ac.in'), 4, 60),
    ('CS504', 'Machine Learning', 'Supervised and unsupervised learning', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'meera.rao@iiitb.ac.in'), 4, 60),
    ('CS505', 'Advanced Algorithms', 'Randomized and approximation algorithms', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'meera.rao@iiitb.ac.in'), 4, 40),
    ('CS506', 'Distributed Systems', 'Consistency, consensus and replication', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'arjun.nair@iiitb.ac.in'), 4, 40),
    ('CS507', 'Deep Learning', 'Neural networks and training', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'sneha.iyer@iiitb.ac.in'), 4, 40),
    ('CS508', 'Software Engineering', 'Requirements, design and testing', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'arjun.nair@iiitb.ac.in'), 2, 80),
    ('CS509', 'Data Mining', 'Mining large datasets', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'sneha.iyer@iiitb.ac.in'), 4, 40),
    ('CS510', 'Compiler Design', 'Parsing, code generation, optimisation', 2025, 'I', (SELECT employee_id FROM employees WHERE email = 'arjun.nair@iiitb.ac.in'), 4, 1);

INSERT INTO course_prerequisite (course_id, prerequisite, description)
SELECT c.course_id, p.course_id, 'Needs ' || p.name
FROM courses c, courses p
WHERE (c.course_code, p.course_code) IN (
    ('CS505', 'CS501'),
    ('CS506', 'CS502'),
    ('CS507', 'CS504'),
    ('CS509', 'CS503'),
    ('CS509', 'CS504')
);

-- CS510 has capacity 1 and is already taken, to show the "course full" error
INSERT INTO student_courses (student_id, course_id)
SELECT s.student_id, c.course_id
FROM students s, courses c
WHERE s.roll_number = 'MT2025002'
  AND c.course_code IN ('CS501', 'CS502', 'CS503', 'CS510');
