# Architecture, database and API

```text
Browser -> Next.js (pages + /api proxy) -> Spring Boot REST API -> PostgreSQL (Supabase)
                                                   `-> Resend (activation and reset emails)
```

- The browser talks only to Next.js. `lib/server/forward.ts` relays cookies and CSRF headers.
- Spring Boot owns authentication, authorisation and business rules. Sessions are held in memory.
- Flyway manages the schema; Hibernate only validates it.
- The application can run as `pathfinder_runtime`, which may read and write application rows but
  cannot change the schema or read the migration history. Flyway uses its own credentials.

## Database

| Table | Holds | Added |
| --- | --- | --- |
| `users` | Sign-in accounts, role, account status | V1 |
| `student_profiles` | Student details and A/L year | V1, V7 |
| `registration_reviews` | Approval and rejection history | V1 |
| `announcements` | Notices | V1, V5 |
| `examinations` | Term tests and examinations, booking window, audience | V2, V10 |
| `exam_bookings` | One row per student and examination; cancellation keeps the row | V2 |
| `study_materials` | Links to externally hosted files, audience | V3, V10 |
| `examination_results` | Term results | V4 |
| `account_activation_tokens` | Hashed single-use tokens | V6 |
| `subjects`, `student_subjects` | Subjects and enrolments | V8 |
| `monthly_assessments`, `monthly_marks` | Monthly assessments and marks | V8, V10 |
| `attendance_sessions`, `attendance_records` | Retired feature; kept for history, unused | V9 |

V11 changes access only: row level security, removal of Supabase API-role privileges, and the
runtime role. The migration files are the authoritative schema definition.

## API

`/api/admin/**` needs the ADMIN role and `/api/student/**` the STUDENT role. A student's identity
always comes from the session, never from a request parameter. Every state-changing request needs a
CSRF token from `GET /api/auth/csrf`.

| Area | Routes |
| --- | --- |
| Public | `GET /api/auth/csrf`, `POST /api/auth/login`, `POST /api/registrations`, `POST /api/activation`, `POST /api/password-reset/request`, `POST /api/password-reset/confirm`, `GET /actuator/health` |
| Session | `GET /api/auth/me`, `POST /api/auth/logout` |
| Registrations (admin) | `GET /api/admin/registrations/pending`, `POST /api/admin/registrations/{studentId}/review` |
| Students (admin) | `GET /api/admin/students`, `GET, PUT /api/admin/students/{id}`, `PUT .../{id}/status`, `POST .../{id}/resend-activation`, `GET, PUT .../{id}/enrolments` |
| Subjects | `GET, POST /api/admin/subjects`, `PUT .../{id}`, `PATCH .../{id}/status`, `GET /api/student/subjects`, `GET, PUT /api/student/enrolments` |
| Assessments (admin) | `GET, POST /api/admin/assessments`, `PUT .../{id}`, `GET .../{id}/marks`, `PUT .../{id}/marks/{studentProfileId}`, `PUT .../{id}/publication` |
| Examinations (admin) | `GET, POST /api/admin/examinations`, `PUT .../{id}`, `PUT .../{id}/status`, `GET .../{id}/eligible-students`, `GET, POST .../{id}/results`, `GET .../{id}/bookings`, `PUT .../{id}/bookings/{bookingId}` |
| Resources and announcements (admin) | `GET, POST /api/admin/resources`, `PUT, DELETE .../{id}`, `PATCH .../{id}/publication`, `GET, POST /api/admin/announcements`, `PUT .../{id}`, `PATCH .../{id}/publication` |
| Student | `GET /api/student/profile`, `/assessments`, `/results`, `/resources`, `/announcements`, `/examinations`, `POST, DELETE /api/student/examinations/{id}/booking` |

Errors are JSON with `status` and `message`: 400 invalid input, 401 not signed in, 403 wrong role or
missing CSRF token, 404 not found, 409 conflict, 429 too many attempts.
