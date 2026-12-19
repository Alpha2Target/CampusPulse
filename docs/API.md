# CampusPulse REST API

Base URL `http://localhost:8080`. JSON everywhere. Authentication is a session cookie (`JSESSIONID`) set by login.
Errors: `{ "timestamp", "status", "error", "message", "fieldErrors": { "field": "message" } }`.
Status codes: 200/201/204 success, 400 validation, 401 not logged in or bad credentials, 403 wrong role, 404 not found, 409 duplicate or has dependants, 422 business rule (not eligible).

## Auth
| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/login` | `{username, password}` returns `{username, role, displayName, studentId}` |
| GET | `/api/auth/me` | current user |
| POST | `/api/auth/logout` | ends session |
| POST | `/api/auth/change-password` | `{currentPassword, newPassword}` (8 to 72 chars) |
| GET | `/api/health` | public; app and database status |

## Admin (role ADMIN)
| Method | Path | Notes |
|---|---|---|
| GET | `/api/admin/dashboard` | totals, status counts, placement %, average and highest package, branch stats, recent applications |
| GET | `/api/admin/students?search&branch&minCgpa&maxCgpa` | |
| GET/POST | `/api/admin/students`, GET `/api/admin/students/{id}` | create body: studentCode, name, email, phone, branch, cgpa, backlogs, skills, graduationYear, password (required on create) |
| PUT | `/api/admin/students/{id}` | password optional (reset) |
| DELETE | `/api/admin/students/{id}?force=false` | 409 if applications exist unless `force=true` |
| GET/POST/PUT/DELETE | `/api/admin/companies[/{id}]` | `?search=`; body: name, website, description, industry; delete supports `force` |
| GET | `/api/admin/drives?search&companyId&state=open|closed` | |
| POST/PUT | `/api/admin/drives[/{id}]` | companyId, jobRole, minCgpa, eligibleBranches ("CSE,IT" or "ALL"), maxBacklogs, packageLpa, description, deadline (yyyy-MM-dd), requiredSkills, graduationYear (optional) |
| DELETE | `/api/admin/drives/{id}?force=false` | |
| GET | `/api/admin/drives/{id}/eligibility` | every student with `eligible`, `reasons[]`, application status |
| GET | `/api/admin/applications?status&driveId&branch&minCgpa&search` | |
| PATCH | `/api/admin/applications/{id}/status` | `{status, adminNotes}`; status in APPLIED, UNDER_REVIEW, SHORTLISTED, SELECTED, REJECTED |
| GET | `/api/admin/reports/students.csv`, `/applications.csv` (same filters), `/placements.csv` | CSV download |

## Student (role STUDENT; acts only on the logged-in student's own record)
| Method | Path | Notes |
|---|---|---|
| GET | `/api/student/dashboard` | profile, counts, recommended drives, recent applications |
| GET/PUT | `/api/student/profile` | PUT body `{phone, skills}` only |
| GET | `/api/student/drives` | each: `{drive, eligible, reasons[], applied, applicationStatus, skillMatchPercent}` |
| GET | `/api/student/drives/{id}` | one drive with verdict |
| POST | `/api/student/drives/{id}/apply` | 201; 409 duplicate; 422 not eligible with reasons |
| GET | `/api/student/applications` | history (admin notes hidden) |
