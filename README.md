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


## Folder structure

```
academic-erp
├── db
│   ├── create_tables.sql
│   ├── alter_tables.sql
│   └── insert_data.sql
├── backend                  Spring Boot
│   └── src/main/java/com/esd/erp
│       ├── config           SecurityConfig (Bearer token + roles)
│       ├── controller       REST endpoints
│       ├── dto
│       ├── entity           JPA entities
│       ├── exception        ApiException + GlobalExceptionHandler
│       ├── repository
│       └── service          business rules
└── frontend                 React
    └── src
        ├── api.js           fetch wrapper (adds token, reads error message)
        ├── auth             AuthContext, googleRedirect, GoogleCallback, GoogleLoginBox
        ├── App.jsx          login + role based page
        └── pages
            ├── CourseSelection.jsx   student page
            └── AdminCourses.jsx      admin page
```

## Database

Only the tables needed for this use case are taken from the given UML:

- `departments` (department_id, name, capacity)
- `employees` (employee_id, first_name, last_name, email, title, department → departments)
- `students` (student_id, roll_number, first_name, last_name, email)
- `courses` (course_id, course_code, name, description, year, term, faculty → employees, credits, capacity)
- `course_prerequisite` (id, course_id → courses, prerequisite → courses, description)
- `student_courses` (id, student_id → students, course_id → courses)

`course_prerequisite` is a self many-to-many on `courses` and `student_courses` is the many-to-many between students and courses.

Scripts:
- `create_tables.sql` - tables with primary keys
- `alter_tables.sql` - foreign keys, unique and check constraints, indexes
- `insert_data.sql` - sample departments, employees, students, 10 courses with prerequisites

## Setup

### Prerequisites

- Java 17 and Maven
- Node.js 18+ and npm
- PostgreSQL 14+
- Two Google (Gmail) accounts: one for Admin, one for Student

### 1. Clone

```bash
git clone https://github.com/<username>/academic-erp.git
cd academic-erp
```

### 2. Google OAuth client

1. Go to Google Cloud Console → APIs & Services → Credentials.
2. Create an **OAuth client ID** of type **Web application**.
3. Under **Authorized redirect URIs** add `http://localhost:5173/auth/callback`.
4. Copy the client ID and the client secret.

### 3. Database

Open `db/insert_data.sql` and change the two emails marked `CHANGE` to your own Google accounts:
- the employee in the `Admin` department → the account you will use as Admin
- student `MT2025001` → the account you will use as Student

Then create the database and run the scripts in order:

```bash
psql -U postgres -c "CREATE DATABASE academic_erp"
psql -U postgres -d academic_erp -f db/create_tables.sql
psql -U postgres -d academic_erp -f db/alter_tables.sql
psql -U postgres -d academic_erp -f db/insert_data.sql
```

To reset the data later, drop and recreate the database and run the three scripts again.

### 4. Backend

```bash
cd backend
cp .env.example .env
```

Fill in `backend/.env`:

```
DB_USERNAME=postgres
DB_PASSWORD=<your postgres password>
GOOGLE_CLIENT_ID=<client id from step 2>
GOOGLE_CLIENT_SECRET=<client secret from step 2>
JWT_SECRET=<any random string of 32 or more characters>
```

Run it:

```bash
mvn spring-boot:run
```

Runs on `http://localhost:8080`. Hibernate is set to `validate`, so the app will not start if the tables are missing.

### 5. Frontend

In a second terminal:

```bash
cd frontend
cp .env.example .env
```

Put the same client ID in `frontend/.env`:

```
VITE_GOOGLE_CLIENT_ID=<client id from step 2>
```

Run it:

```bash
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` to the backend, so no CORS setup is needed.

(On Windows use `copy` instead of `cp`.)

### Config and secrets

- `backend/.env` and `frontend/.env` hold local values and are ignored by git. Only the `.env.example` files are committed.
- `application.properties` reads `DB_USERNAME`, `DB_PASSWORD`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` and `JWT_SECRET` from `backend/.env` (or from real environment variables).
- The Google client ID is public (it is visible in the browser anyway). The DB password, client secret and JWT secret must stay private.

## How login works

1. React sends the browser to Google (`frontend/src/auth/googleRedirect.js`, authorization code flow with PKCE). Google redirects back to `/auth/callback` with a one-time code.
2. React sends the code and PKCE verifier to `POST /api/auth/google`. The backend exchanges them for Google's ID token using the client secret. Google's token is never stored.
3. The backend (`GoogleTokenVerifier`) checks the signature with Google's public keys, the issuer, the expiry and the audience (our client id), and requires a verified email.
4. The email is looked up in the database. If it is registered, the backend answers with its **own** token (`{ accessToken, tokenType, expiresIn }`, valid for one hour). Otherwise: 403.
5. React keeps `{ token, user }` in `sessionStorage` (`AuthContext`) and sends `Authorization: Bearer <our token>` on every API call.
6. Spring Security (oauth2 resource server) verifies our token; the role (`ROLE_ADMIN` / `ROLE_STUDENT`) is always read from the database by email, never from a token.

There are no cookies and no server session, so no CSRF handling is needed. Logout just clears the session in the browser.

## API

| Method | URL | Role | Description |
|--------|-----|------|-------------|
| POST | `/api/auth/google` | no login needed | exchange Google code for our token, body `{ "code": "...", "codeVerifier": "..." }` |
| GET | `/api/me` | any logged in | name and role of current user |
| GET | `/api/courses` | Admin, Student | all courses with professor, prerequisites, enrolled count |
| GET | `/api/registrations/me` | Student | ids of courses the student has selected |
| PUT | `/api/registrations/me` | Student | save selection, body `{ "courseIds": [1,2,3,4] }` |
| GET | `/api/admin/courses/{id}/students` | Admin | students enrolled in a course |

Swagger UI is at `http://localhost:8080/swagger-ui/index.html`.


## Validations and error handling

Checked in the frontend (checkbox gets disabled) and again in the backend (`RegistrationService`):

| Case | Response |
|------|----------|
| Less than 4 or more than 6 courses | 400 - Select minimum 4 and maximum 6 courses |
| Prerequisite not selected | 400 - CS505 requires CS501 to be selected |
| Same course sent twice | 400 |
| Course id does not exist | 400 |
| Course is full (CS510 in sample data has 1 seat and is taken) | 409 - CS510 is full |
| Dropping a course that is already graded | 409 - CS501 is already graded and cannot be dropped |
| Wrong JSON / non numeric id | 400 - Malformed request |
| Wrong HTTP method (e.g. POST instead of PUT) | 405 |
| Body is not JSON | 415 - Request body must be JSON |
| Course not found (admin) | 404 |
| No token / expired token | 401, frontend logs out |
| Student calling admin API or vice versa | 403 |
| Invalid or already used Google code | 401 - Invalid Google token |
| Unregistered Google account | 403 - User not registered or invalid credentials |
| Wrong role picked on login page | frontend shows - User not registered or invalid credentials |


## Some Example flow

Normal flow: log in as the student → tick CS501, CS502, CS503, CS504 → CS505/CS506/CS507/CS509 become selectable → save. Log in as admin → View students on CS501 → the student is listed.

Exception flow: save with only 3 courses; try CS510 (full); log in with an unregistered account; call `/api/admin/...` with the student's token.

## Where to change things

- Min/max course limit: `RegistrationService` (`MIN_COURSES`, `MAX_COURSES`), `SelectionRequest` (`@Size`) and `CourseSelection.jsx` (`MIN`, `MAX`)
- Selection rules (prerequisite, capacity): `RegistrationService.saveSelection`
- Role mapping: `UserService.findRole`
- URL access per role: `SecurityConfig.filterChain`
- Error messages / status codes: `GlobalExceptionHandler`
- New field on course: `courses` table in `create_tables.sql` → `Course` entity → `CourseDto` → `CourseService.toDto` → the table in `CourseSelection.jsx` / `AdminCourses.jsx`
- New endpoint: controller → service → repository