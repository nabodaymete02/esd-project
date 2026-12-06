# Academic ERP - Student Course Selection (1.3)
Author : Naboday Mete MT2026058

This is an course-work mini project (ESD mini project). 
This repo implements one use case of the Academic ERP.

## Problem statement

**1.3 Student Course Selection**
 Display a list of courses including their professor and prerequisites (if any). Allow a student to select a minimum 4 and maximum 6 courses. Only allow selection of a course if its prerequisite has already been selected.

Requirements followed from the project deliverables:
- Login with Google OAuth, with two roles: Admin and Normal User (Student), using separate email accounts.
- Works beyond the happy path: invalid input returns a clear message and a proper status code, never a 500 for an expected error.
- Database design based on the given Academic-ERP UML (create / alter / insert scripts in `db/`).

Tech used: Spring Boot, React, PostgreSQL, Google OAuth.

## Roles

| Role | Who | What they can do |
|------|-----|------------------|
| Student (normal user) | email present in `students` table | view courses, select 4-6 courses, update selection |
| Admin | email present in `employees` table with department `Admin` | view all courses and the students enrolled in each |

