# CampusPulse

Placement eligibility and tracking system for a college placement cell.
Java 17, Spring Boot 3.3, Spring Security, Spring Data JPA (Hibernate), MySQL 8, REST APIs, vanilla HTML/CSS/JS frontend.

## What it does

- **Admin (placement cell):** manage students, companies and placement drives; see who is eligible for each drive and why others are not; review applications (shortlist, select, reject, internal notes); dashboard with placement statistics; CSV reports.
- **Student:** sees every drive with a personal verdict (**Eligible / Not eligible with the exact reasons**), applies to eligible drives, tracks application status, edits phone and skills, changes password.
- **Eligibility engine** (`EligibilityService`): CGPA, branch, active backlogs, application deadline (inclusive), optional graduation batch. All inputs come from database records. Required skills are shown as a skills match percentage and do not block applying.
- **Security:** BCrypt password hashing, session login, role based access (`/api/admin/**` admin only, `/api/student/**` student only). Student endpoints never accept a student ID; they use the student linked to the logged-in account.

## Setup on Windows (about 10 minutes)

Prerequisites already on your machine: Java 17, MySQL 8 service running, database `campuspulse`.

1. Open PowerShell in your existing project folder (`C:\Users\LAKSHYA\Downloads\campuspulse\campuspulse`).
2. Remove the old generated sources and pom (keeps `mvnw`, `mvnw.cmd` and `.mvn`):
   ```powershell
   Remove-Item .\src -Recurse -Force
   Remove-Item .\pom.xml -Force
   ```
3. Extract the ZIP **into this same folder**, replacing files:
   ```powershell
   Expand-Archive -Path "$HOME\Downloads\campuspulse-final.zip" -DestinationPath . -Force
   ```
4. Put your MySQL password in one place: copy `local.properties.example` to `local.properties` and edit the password line.
   ```powershell
   Copy-Item local.properties.example local.properties
   notepad local.properties
   ```
   (`local.properties` is git-ignored, so the password never goes to GitHub. If you skip this, `run.cmd` asks for the password.)
5. Run:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   or `.\run.cmd`.
6. Open http://localhost:8080

Tables are created automatically (all prefixed `cp_`, so old tables from earlier attempts do not clash). Demo data is inserted only when the database is empty.

### Demo logins (local demo only)

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `Admin@123` |
| Student | `CP2025001` ... `CP2025010` | `Student@123` |

Good things to try: log in as `CP2025004` (6.40 CGPA, 2 backlogs) and see the exact ineligibility reasons; `CP2025009` (batch 2026) is rejected by batch-restricted drives; `CP2025001` is eligible for most drives. The Accenture drive is already closed to show deadline handling.

Change them with environment variables or `application.properties`: `CAMPUSPULSE_ADMIN_USER`, `CAMPUSPULSE_ADMIN_PASSWORD`, `CAMPUSPULSE_DEMO_STUDENT_PASSWORD`, `CAMPUSPULSE_SEED_DEMO=false` (no demo data).

### Fresh start

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "DROP DATABASE campuspulse; CREATE DATABASE campuspulse;"
```

## Run tests

```powershell
.\mvnw.cmd test
```
Tests use an in-memory H2 database (no MySQL needed): unit tests for the eligibility engine and an integration test covering login, authorization, student/company/drive creation, eligibility, apply, duplicate prevention, status changes, dashboard and CSV.

## Push to GitHub

```powershell
git init
git add .
git commit -m "CampusPulse: placement eligibility and tracking system"
git branch -M main
git remote add origin https://github.com/<your-username>/campuspulse.git
git push -u origin main
```

## Project structure

```
src/main/java/com/campuspulse/campuspulse/
  config/      SecurityConfig, DataInitializer (admin + demo data)
  controller/  REST controllers (Auth, Admin*, StudentPortal, Health)
  dto/         request/response records with Bean Validation
  entity/      AppUser, Student, Company, PlacementDrive, JobApplication
  repository/  Spring Data JPA repositories
  service/     business logic incl. EligibilityService
  exception/   custom exceptions + GlobalExceptionHandler
  security/    UserDetailsService, CurrentUserService
src/main/resources/static/   index.html, css/, js/ (login, admin and student apps)
docs/API.md  REST API reference
```

## Reports

CSV (UTF-8 with BOM, opens correctly in Excel): students, applications (supports the same filters as the Applications page), placements. Native `.xlsx` export is not implemented. Cells starting with `= + - @` are prefixed with `'` to prevent spreadsheet formula injection.

## Design decisions and limitations (local demo, not production)

- Session cookie auth (HttpOnly, SameSite=Lax); CSRF tokens are disabled because the SPA is same-origin. For production enable CSRF protection, HTTPS (`server.servlet.session.cookie.secure=true`) and login rate limiting.
- Default admin/demo passwords are for local use. Change them for anything shared.
- Search and filters run in Java over database records (fine for campus scale, thousands of rows). Move to JPQL/Specifications for larger data.
- Hibernate `ddl-auto=update` creates the schema. For production use Flyway/Liquibase migrations.
- Deleting a record that still has dependants asks for confirmation and then removes the dependants (students: their applications; drives: applications; companies: drives and applications).
- Admin notes on applications are internal and not returned to students.
- Statuses can be moved freely between APPLIED, UNDER_REVIEW, SHORTLISTED, SELECTED, REJECTED (no enforced workflow order).
