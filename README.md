# PathFinder

PathFinder is a student results and learning resources application for Sri Lankan G.C.E. A/L Commerce students.

## Architecture

```text
Next.js browser UI → Next.js API routes → Spring Boot REST API → PostgreSQL (Supabase)
```

The browser uses same-origin Next.js routes for backend requests. Spring Boot owns authentication, authorization, academic business rules, and database access. Student results and resource metadata are retrieved through authenticated backend endpoints; the browser does not query Supabase for academic records.

Authentication uses Spring Security sessions and CSRF tokens. Administrators manage academic data. Students can manage their own subject enrolments and view their own published results. Resource links point to external HTTPS providers; PathFinder authentication protects the resource list, while each provider's sharing settings determine access to the linked file.

## Prerequisites

- Java 21
- Node.js and npm compatible with the versions used by the repository
- A PostgreSQL database whose schema matches the checked-in Flyway migrations
- Backend-only environment configuration for the database and email service

## Environment configuration

The backend reads these names from its process environment (and may import a local `backend/.env` file through Spring configuration):

| Variable | Purpose |
| --- | --- |
| `DB_URL` | Spring datasource and Flyway JDBC URL |
| `DB_USERNAME`, `DB_PASSWORD` | Account the application runs as |
| `FLYWAY_DB_USERNAME`, `FLYWAY_DB_PASSWORD` | Account that runs migrations; defaults to the two above |
| `RESEND_API_KEY` | Email delivery API credential |
| `RESEND_FROM_EMAIL` | Sender address used for registration messages |
| `FRONTEND_URL` | Frontend origin used in activation links; defaults to the local frontend origin |
| `SESSION_COOKIE_SECURE` | Set to `true` when served over HTTPS; defaults to `false` for local development |
| `ADMIN_EMAIL` | Optional bootstrap administrator email |
| `ADMIN_PASSWORD` | Optional bootstrap administrator password |
| `PROXY_SHARED_SECRET` | Same value on frontend and backend; enables per-visitor rate limits |
| `CLIENT_IP_HEADER` | Frontend only: header your host sets with the visitor's address |

The frontend server uses `BACKEND_API_URL` to reach Spring Boot. `NEXT_PUBLIC_CONTACT_EMAIL` (optional, read at build time) is the public address shown on the Contact page. Do not put database or email credentials in `NEXT_PUBLIC_*` variables. Keep local environment files out of Git and do not include secret values in logs or support reports.

Flyway uses `DB_URL` with its own credentials when they are set. It is enabled by the current backend configuration, so starting Spring Boot can apply pending migrations. Confirm the database identity and pending migration set before starting against any shared database. Never point a local run at the staging project by accident.

## Run locally

Start the backend from `backend/` after securely configuring its required environment and verifying the database target:

```sh
cd backend
./mvnw spring-boot:run
```

Spring Boot listens on `http://localhost:8080` by default. The backend requires PostgreSQL during application startup because JPA validates the schema and Flyway is enabled. Email-dependent flows also require the email service configuration.

Start the frontend from the repository root in a second terminal:

```sh
BACKEND_API_URL=http://localhost:8080 npm run dev
```

The frontend is available at `http://localhost:3000`. Without the backend, public pages can render, but authentication and protected API workflows are unavailable.

## Main workflows

- Public pages: `/`, `/about`, and `/contact`
- Registration: `/register`, followed by activation at `/activate`
- Login and session: `/login`; logout is available from the navigation menu
- Administrator workspace: `/admin/dashboard`
- Student workspace: `/student/dashboard`
- Student results: `/marks`
- Student learning resources: `/resources`

Backend API groups include `/api/auth/*`, `/api/registrations`, `/api/activation`, `/api/admin/*`, and `/api/student/*`. Admin endpoints include student search/detail and student-subject enrolment management. Student endpoints include the signed-in profile, own enrolments, published results, announcements, and published resource metadata. Admin and student access is enforced by Spring Security roles; state-changing requests require CSRF tokens.

Accounts are `PENDING`, `APPROVED`, `REJECTED`, `ACTIVE` or `SUSPENDED`. Admins review pending registrations; approved students activate through an emailed link, which an admin can resend. Suspending a student ends their sessions and blocks sign-in until reactivation.

Password recovery is at `/forgot-password`; links expire after 30 minutes and work once. Sign-in is limited to five attempts per email and visitor in 15 minutes (per email when the visitor address is not configured). Public forms have per-visitor hourly limits. Limits are held in memory, so they apply per backend instance.

Examinations move from draft to published (visible to students) and then completed, or can be cancelled. Students book a seat while booking is open and seats remain, and can cancel until the examination starts; an administrator then records who attended.

## Who sees what

Resources and term examinations are published to all students, to one batch, or to one subject in one batch. Monthly assessments can also target one subject across every batch. A student's batch is the A/L examination year on their profile; their subjects are their active enrolments. The backend enforces this in the student APIs. Records that existed before V10 keep their previous visibility. A student with no A/L year only receives what is not limited to a batch.

## Database and migrations

Flyway migration files are in `backend/src/main/resources/db/migration/`. V1–V8 are the existing schema history; V9 created legacy attendance tables that are retained but no longer used by the application; V10 adds audience targeting and V11 restricts database access (see [docs/DATABASE_SECURITY_ROLLOUT.md](docs/DATABASE_SECURITY_ROLLOUT.md)). Do not edit migrations already applied to a database. Add a new versioned migration for a necessary schema change only after checking migration history and schema compatibility. Do not run the legacy SQL under `supabase/migrations/` against the Flyway-managed database.

## Verification

Frontend TypeScript check:

```sh
npx tsc --noEmit --incremental false
```

Frontend production build:

```sh
npm run build
```

Backend test suite:

```sh
cd backend
./mvnw test
```

CI runs three jobs: frontend type check and build; backend tests, including an application-flow test
against a throwaway PostgreSQL (only when `PATHFINDER_IT_DB_URL` points at localhost); and browser
tests in `e2e/` against the whole stack with a stand-in email server. The browser tests cover
registration to activation, sign-in and recovery, the admin and student workflows, access control,
accessibility (axe) and phone, tablet and desktop widths.

## More documentation

- [Architecture, database and API](docs/ARCHITECTURE.md)
- [Admin and student guide](docs/USER_GUIDE.md)
- [Database security](docs/DATABASE_SECURITY_ROLLOUT.md), with read-only checks in `scripts/verify_database.sql`

## Deployment and status

See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md). **V1 is not yet cleared for production:** complete the
go-live checklist there first.

## Known limitations

- One backend instance only (in-memory sessions and rate limits).
- Admin lists are not paginated.
- Students cannot edit their own profile; an administrator does it.
- Registration tells the applicant when an email address or NIC is already registered.
- Resource files are hosted externally and follow the provider's sharing settings.
- Fonts load from Google Fonts.
- A cancelled booking does not record whether the student or an examination cancellation caused it, or when.
- A failed approval email is only logged; re-send it from the student's record.
