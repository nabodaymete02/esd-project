-- Constraints, foreign keys and indexes

ALTER TABLE departments ADD CONSTRAINT uk_department_name UNIQUE (name);
ALTER TABLE departments ADD CONSTRAINT chk_department_capacity CHECK (capacity > 0);

CREATE UNIQUE INDEX uk_employee_email ON employees (lower(email));
ALTER TABLE employees ADD CONSTRAINT fk_employee_department
    FOREIGN KEY (department) REFERENCES departments (department_id);

ALTER TABLE students ADD CONSTRAINT uk_student_roll UNIQUE (roll_number);
CREATE UNIQUE INDEX uk_student_email ON students (lower(email));
ALTER TABLE students ADD CONSTRAINT chk_student_cgpa CHECK (cgpa BETWEEN 0 AND 4);
ALTER TABLE students ADD CONSTRAINT chk_student_credits CHECK (total_credits >= 0);

ALTER TABLE courses ADD CONSTRAINT uk_course_code UNIQUE (course_code);
ALTER TABLE courses ADD CONSTRAINT chk_course_credits CHECK (credits > 0);
ALTER TABLE courses ADD CONSTRAINT chk_course_capacity CHECK (capacity > 0);
ALTER TABLE courses ADD CONSTRAINT fk_course_faculty
    FOREIGN KEY (faculty) REFERENCES employees (employee_id) ON DELETE SET NULL;

ALTER TABLE course_prerequisite ADD CONSTRAINT uk_course_prerequisite UNIQUE (course_id, prerequisite);
ALTER TABLE course_prerequisite ADD CONSTRAINT chk_not_self CHECK (course_id <> prerequisite);
ALTER TABLE course_prerequisite ADD CONSTRAINT fk_prereq_course
    FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE;
ALTER TABLE course_prerequisite ADD CONSTRAINT fk_prereq_prerequisite
    FOREIGN KEY (prerequisite) REFERENCES courses (course_id) ON DELETE CASCADE;

ALTER TABLE student_courses ADD CONSTRAINT uk_student_course UNIQUE (student_id, course_id);
ALTER TABLE student_courses ADD CONSTRAINT fk_sc_student
    FOREIGN KEY (student_id) REFERENCES students (student_id) ON DELETE CASCADE;
ALTER TABLE student_courses ADD CONSTRAINT fk_sc_course
    FOREIGN KEY (course_id) REFERENCES courses (course_id) ON DELETE CASCADE;

CREATE INDEX idx_course_faculty ON courses (faculty);
CREATE INDEX idx_sc_course ON student_courses (course_id);

ALTER TABLE refresh_tokens ADD CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash);
ALTER TABLE refresh_tokens ADD CONSTRAINT chk_refresh_expiry CHECK (expires_at > issued_at);
CREATE INDEX idx_refresh_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_expires ON refresh_tokens (expires_at);
