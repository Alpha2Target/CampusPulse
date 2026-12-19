# CampusPulse

**Placement eligibility and tracking system for college placement cells.**

CampusPulse lets a placement cell publish drives, automatically checks which students are eligible (and tells the others exactly why they are not), and tracks every application from "Applied" to "Selected".

![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-6db33f)
![MySQL 8](https://img.shields.io/badge/MySQL-8-4479a1)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6-6db33f)
![Maven](https://img.shields.io/badge/Build-Maven-c71a36)

<!-- Add your screenshots to docs/screenshots/ and keep these lines -->
![Login](docs/screenshots/login.png)
![Admin dashboard](docs/screenshots/admin-dashboard.png)
![Student drives with eligibility verdicts](docs/screenshots/student-drives.png)

---

## Features

### Placement cell (admin)
- Manage **students**, **companies** and **placement drives** (add, edit, safe delete, search, filters by branch and CGPA).
- See, for any drive, **which students are eligible and the exact reason for each student who is not**.
- Review **applications**: filter, shortlist, select, reject, set any status, add internal notes.
- **Dashboard**: total students, companies, drives, applications, shortlisted, selected, placement rate, average and highest package, branch-wise placement, recent activity.
- **CSV reports** (open directly in Excel): students, applications, placements.

### Student
- Personal dashboard with recommended drives and application status.
- Every drive shows an **Eligible / Not eligible** verdict with reasons, plus a skills match percentage.
- Apply to eligible drives (duplicates are blocked), track application history.
- Edit phone and skills, change password.

### Eligibility engine
A student is eligible for a drive only if all of these hold (all values read from database records):

| Rule | Check |
|---|---|
| CGPA | student CGPA is at least the drive minimum |
| Backlogs | active backlogs do not exceed the drive maximum |
| Branch | student branch is in the drive's eligible branches (or the drive allows `ALL`) |
| Deadline | today is on or before the application deadline |
| Batch (optional) | graduation year matches, if the drive is limited to one batch |

Example verdict shown to a student:

> **Not eligible**
> - CGPA 6.40 is below the minimum of 7.00
> - You have 2 backlog(s); this drive allows at most 0

Required skills are informational: they produce a skills match percentage and do not block applying.

---

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Validation, Security) |
| Database | MySQL 8, Hibernate (schema auto-created) |
| Security | Spring Security, BCrypt, session cookie, role-based access |
| Frontend | HTML, CSS and vanilla JavaScript (ES modules), no build step |
| Build | Maven (Maven Wrapper) |
| Tests | JUnit 5, MockMvc, H2 (in-memory, tests only) |

## Architecture

Layered design: **Controller → Service → Repository → Database**, with DTOs at the API boundary.

```
src/main/java/com/campuspulse/campuspulse/
  config/       SecurityConfig, DataInitializer (first admin + demo data)
  controller/   REST controllers: Auth, AdminStudent/Company/Drive/Application/Dashboard, StudentPortal, Health
  dto/          Request/response records with Bean Validation
  entity/       AppUser, Student, Company, PlacementDrive, JobApplication
  repository/   Spring Data JPA repositories
  service/      Business logic, including EligibilityService
  exception/    Custom exceptions and GlobalExceptionHandler (consistent JSON errors)
  security/     UserDetailsService, CurrentUserService
src/main/resources/static/   index.html, css/, js/ (login, admin app, student app)
src/test/                    Unit and integration tests
docs/API.md                  REST API reference
```

Entity relationships: `AppUser` (login) links to `Student` (STUDENT accounts only); `PlacementDrive` belongs to a `Company`; `JobApplication` links a `Student` to a `PlacementDrive` with a **unique (student, drive) constraint** that prevents duplicate applications.

## Security

- Passwords hashed with **BCrypt**; password hashes are never returned by any API.
- `/api/admin/**` requires role `ADMIN`; `/api/student/**` requires role `STUDENT`.
- Student endpoints never accept a student ID. The student is resolved from the **logged-in account**, so one student cannot read another student's profile or applications.
- Session cookie is `HttpOnly` and `SameSite=Lax`; session id is regenerated on login.
- Input validated with Bean Validation; user-provided text is HTML-escaped in the UI; CSV cells that start with `= + - @` are neutralised to prevent formula injection.
- Admin notes on applications are internal and hidden from students.
- No secrets in the repository: the database password lives in the git-ignored `local.properties` (or the `DB_PASSWORD` environment variable).

---

## Getting started

### Prerequisites
- Java 17
- MySQL 8 running locally, with an empty database named `campuspulse`
- Git

```sql
CREATE DATABASE campuspulse;
```

### 1. Clone
```bash
git clone https://github.com/Alpha2Target/CampusPulse.git
cd CampusPulse
```

### 2. Configure the database password (one place)
Copy the example file and put your MySQL password in it:

```powershell
# Windows PowerShell
Copy-Item local.properties.example local.properties
notepad local.properties
```
```bash
# macOS / Linux
cp local.properties.example local.properties
```

`local.properties`:
```properties
spring.datasource.password=your_mysql_password
```

The default database user is `root` on `localhost:3306`. Override with `spring.datasource.username` in `local.properties`, or with the environment variables `DB_USERNAME`, `DB_PASSWORD` and `DB_URL`.

### 3. Run
```powershell
.\mvnw.cmd spring-boot:run      # Windows
```
```bash
./mvnw spring-boot:run          # macOS / Linux
```
Windows users can also run `.\run.cmd`, which asks for the password if `local.properties` is missing.

### 4. Open
http://localhost:8080

Tables are created automatically (all prefixed `cp_`). Demo data is inserted only when the database is empty.

### Demo accounts (local demo only)

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `Admin@123` |
| Students | `CP2025001` to `CP2025010` | `Student@123` |

Things worth trying:
- Log in as **`CP2025004`** (CGPA 6.40, 2 backlogs) and open Drives to see detailed ineligibility reasons.
- Log in as **`CP2025009`** (batch 2026) to see batch-restricted drives rejected.
- Log in as **`CP2025001`**, apply to a drive, then log in as admin and shortlist or select the candidate.
- As admin, open **Drives → Eligibility** to see every student's verdict for a drive.

Change credentials with environment variables: `CAMPUSPULSE_ADMIN_USER`, `CAMPUSPULSE_ADMIN_PASSWORD`, `CAMPUSPULSE_DEMO_STUDENT_PASSWORD`. Set `CAMPUSPULSE_SEED_DEMO=false` to skip demo data.

### Reset the database
```sql
DROP DATABASE campuspulse;
CREATE DATABASE campuspulse;
```

---

## Running the tests

```bash
./mvnw test
```

Tests use an in-memory H2 database, so MySQL is not needed. They cover:
- Eligibility rules (CGPA, backlogs, branch, deadline boundary, batch, multiple reasons, skills match)
- Login, wrong credentials and unauthenticated access
- Role-based authorization (student blocked from admin APIs, admin has no student profile)
- Student, company and drive creation and validation
- Applying, duplicate prevention, ineligible and expired-drive rejection
- Application status changes
- Dashboard statistics and CSV reports
- Safe deletion with dependants

## API

Full reference in [docs/API.md](docs/API.md). Overview:

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`, `POST /api/auth/change-password` |
| Admin | `/api/admin/students`, `/companies`, `/drives` (+ `/{id}/eligibility`), `/applications` (+ `/{id}/status`), `/dashboard`, `/reports/*.csv` |
| Student | `/api/student/dashboard`, `/profile`, `/drives`, `/drives/{id}/apply`, `/applications` |
| Health | `GET /api/health` |

Errors are consistent JSON (`status`, `message`, `fieldErrors`) with proper codes: 400 validation, 401 not logged in, 403 wrong role, 404 not found, 409 duplicate or has dependants, 422 not eligible.

---

## Design decisions and limitations

This is a local portfolio demo, not a production deployment.

- **CSRF:** disabled because the single-page app is served from the same origin and uses a `SameSite=Lax` cookie. Enable CSRF protection, HTTPS and secure cookies before any public deployment.
- **Demo credentials** are defaults for local use. Change them for anything shared.
- **Search and filters** run in Java over database records, which is fine for campus scale. Use JPQL or Specifications for much larger datasets.
- **Schema** is managed by Hibernate `ddl-auto=update`. Use Flyway or Liquibase for production.
- **Reports** are CSV (UTF-8, Excel compatible). Native `.xlsx` export is not implemented.
- **Status workflow:** admins can move an application between any statuses; no enforced order.
- **Deleting** a record with dependants asks for confirmation and then removes the dependants (student: applications; drive: applications; company: drives and applications).
- No email notifications, no resume upload, no login rate limiting.

## Possible improvements
- Email notifications on status changes
- Resume upload and drive-wise eligibility export
- Native `.xlsx` export
- Docker Compose setup with MySQL
- Flyway migrations and CSRF-protected production profile

## License

Released for educational and portfolio use.
