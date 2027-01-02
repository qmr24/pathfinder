# Deploying PathFinder V1

```text
Browser --HTTPS--> Next.js (frontend + API proxy) --HTTPS--> Spring Boot --TLS--> Supabase PostgreSQL
```

Deploy to a separate staging project first. Do not test against real student data.

## 1. Frontend

Any Node 22 host that runs a Next.js server (`npm ci && npm run build && npm start`), or Vercel.
Vercel's Hobby plan is limited to non-commercial personal use, so an institution will normally
need a paid plan.

| Variable | Value |
| --- | --- |
| `BACKEND_API_URL` | HTTPS URL of the backend (server-side only) |
| `PROXY_SHARED_SECRET` | Long random value, same as the backend (`openssl rand -hex 32`) |
| `CLIENT_IP_HEADER` | A header the host itself sets: `x-forwarded-for` on Vercel, `x-real-ip` on Railway |
| `NEXT_PUBLIC_CONTACT_EMAIL` | Optional public address, read at build time |

Without the last two server settings, sign-in limits fall back to five attempts per account, which
lets anyone temporarily lock a known account.

## 2. Backend

One always-on instance (not serverless, not sleeping on idle) with Java 21, in the same region as
the database, with at least 512 MB of memory.

```sh
cd backend
./mvnw -B package -DskipTests      # run the tests in CI first
java -jar target/*.jar
```

| Variable | Value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` (secure session cookie, graceful shutdown, small pool) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | See Supabase below; the application account |
| `FLYWAY_DB_USERNAME`, `FLYWAY_DB_PASSWORD` | Migration account, if different |
| `DB_POOL_SIZE` | Optional, default 5 |
| `RESEND_API_KEY`, `RESEND_FROM_EMAIL` | See email below |
| `FRONTEND_URL` | Public HTTPS URL of the frontend, used in emailed links |
| `PROXY_SHARED_SECRET` | Same as the frontend |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Only for creating the first administrator; remove afterwards |

The administrator initializer only creates a missing account. Changing `ADMIN_PASSWORD` does not
change an existing password; use "Forgot your password?".

Store secrets in the host's secret settings, never in Git. If the host allows it, let only the
frontend reach the backend.

## 3. HTTPS and cookies

HTTPS is required on both hops. With the `prod` profile the session cookie is `Secure`, `HttpOnly`
and `SameSite=Lax`, and sessions expire after 30 idle minutes. The frontend sends HSTS. State-changing
requests need a CSRF token.

## 4. Supabase

- A long-running backend on an IPv4 host should use the **session pooler** (port 5432), with user
  `postgres.<project-ref>`; the direct connection needs IPv6 or the IPv4 add-on. Do not use the
  transaction pooler (6543).
- `DB_URL=jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require`
- PathFinder does not use Supabase's Data API, Auth or Storage. Turn off or restrict access that
  nothing uses, after checking for other consumers.

## 5. Email (Resend)

Verify your sending domain (SPF/DKIM records), create a sending-only API key and set
`RESEND_FROM_EMAIL` to an address on that domain. The free plan allows 100 emails a day, so approve
large intakes in batches or upgrade. A failed approval email can be re-sent from the student's record.

## 6. Migrations and backups

Flyway runs **every time the backend starts**, including a local start whose `backend/.env` points at
a real database. This release includes `V9__class_attendance.sql`, `V10__audience_targeting.sql` and
`V11__secure_public_api_access.sql`: back up first, and start against staging before the main database.
V10 adds audience columns, keeps existing records
visible to the same students, and replaces the monthly-assessment uniqueness rule with one that
allows the same number for different batches.

1. Before the first start against an existing database, compare `flyway_schema_history` with
   `backend/src/main/resources/db/migration` (`flyway info` and `flyway validate`, which change
   nothing). Stop if a checksum differs or anything is pending that you did not expect.
2. Back up before every release that adds a migration:
   `pg_dump --format=custom --no-owner --file=pathfinder-$(date +%F).dump "<connection string>"`
3. Supabase makes daily backups on paid plans only; free projects need their own scheduled dumps.
   Keep copies off Supabase, encrypted, with restricted access.
4. Practise a restore into an empty project before going live, and then periodically.
5. Never edit an applied migration. Add a new version.

## 7. Health, logs and monitoring

- Backend health: `GET /actuator/health` (includes the database). Frontend: `GET /`.
- Point an uptime monitor at both, with email alerts.
- Collect backend stdout in the host's log viewer. Alert on `ERROR` lines ("Unhandled error",
  "Call to an external service failed"). Consider an error tracker such as Sentry; make sure it does
  not capture request bodies, which contain personal data.
- Watch database size, connection count and the Resend quota.

## 8. Single-instance limits

Sessions and rate-limit counters live in the backend's memory:

- a restart or deploy signs everyone out and resets the limits;
- a second instance would not share sessions (users would be signed out at random) or limits;
- anonymous CSRF requests create sessions, so put a request-rate limit at the host or CDN.

To run more than one instance, move sessions and counters to a shared store (for example Spring
Session with Redis) first. Admin lists are not paginated; review this beyond a few hundred students.

## 9. Free-plan limits and capacity

Checked 2 January 2027; confirm on the providers' pricing pages.

| Service | Free limit | What happens |
| --- | --- | --- |
| Supabase | 500 MB database, 5 GB egress, 2 active projects | Plan usage must be reduced or the plan upgraded |
| Supabase | Paused after 1 week of inactivity | PathFinder is unavailable until the project is restored, for example after a holiday |
| Supabase | No automatic backups | Schedule your own `pg_dump` (section 6) |
| Resend | 100 emails a day, 3,000 a month | Further sends fail with HTTP 429 and are not retried; re-send activation from the student's record, and ask reset users to try again |

Storage estimate: 1,000 synthetic students with three subjects, 72 monthly marks, six bookings and
six results each added about 23 MB, indexes included, on PostgreSQL 16. Database size is therefore
unlikely to be the first limit. This is not a load test: concurrent users have not been measured,
and unpaginated admin lists and the single backend instance are likely to matter sooner.

## 9. Go-live checklist

- [ ] Database access review completed and approved (kept outside this public repository)
- [ ] Existing administrator accounts reviewed
- [ ] Backup taken and a restore practised
- [ ] Flyway history matches the repository
- [ ] Staging walk-through with real email delivery, on a phone and a computer
- [ ] Monitoring and alerts configured
- [ ] Privacy notice and data-retention decision for student records
