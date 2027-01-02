# Database security rollout

## Scope

PathFinder uses Spring Boot JDBC for application data. The browser must use the
Next.js proxy and Spring Boot APIs; it must not query PathFinder's public-schema
tables through the Supabase Data API.

The migration `V11__secure_public_api_access.sql` is designed to:

- Create a restricted `pathfinder_runtime` PostgreSQL login role (without
  setting a password in source control).
- Remove direct table and sequence privileges from `anon`, `authenticated`,
  and `service_role` on the public schema.
- Enable RLS on every PathFinder public table.
- Give the runtime role explicit CRUD grants and RLS policies on application
  tables, but not on `flyway_schema_history`.
- Revoke automatic Data API grants on future public tables and sequences
  created by the Flyway `postgres` role.

The migration does not delete, truncate, rewrite, or copy application rows.
It does not alter Supabase Auth or Storage schemas.

## Before applying to an existing database

Check what is already applied; do not rely on this document for the state of any database. Run
`scripts/verify_database.sql` (read-only) or `flyway info` and `flyway validate`. Do not edit V10 or
V11 once either is recorded in a history table, and do not run V11 by hand.

V11 alters `flyway_schema_history`. Keep `spring.flyway.postgresql.transactional-lock=false`;
without it the application hangs on startup while applying V11.

V11 expects the migration account to be `postgres`. If `pathfinder_runtime` already exists on a
server where that account is not a superuser, check V11's `ALTER ROLE` on staging first.

## Rollout sequence

1. Take and verify a recoverable database backup.
2. Review V10 and V11 against the live schema and Flyway history.
3. Confirm the frontend contains no direct Supabase Data API queries for
   PathFinder application tables.
4. Apply V10 and V11 through the controlled Flyway migration account.
5. Set a strong password for `pathfinder_runtime` outside source control.
6. Configure backend environment variables:
   - `DB_USERNAME=pathfinder_runtime`
   - `DB_PASSWORD=<runtime-role-password>`
   - `FLYWAY_DB_USERNAME=<migration-role>`
   - `FLYWAY_DB_PASSWORD=<migration-role-password>`
7. Keep the migration account out of normal application runtime configuration.
8. Restart the backend and verify database connectivity.
9. Test registration, admin approval, activation, login, logout, student
   dashboard, resources, assessments, marks, examinations, bookings, results,
   and announcements.
10. Verify that `anon`, `authenticated`, and `service_role` cannot read or
    modify any PathFinder public table through the Data API.
11. Re-run Supabase security issues/advisors and verify the RLS-disabled
    finding is resolved.

## Runtime role model

The runtime role is intentionally a trusted service identity. Its RLS policies
permit it to access application rows because Spring Security and backend
service-layer checks enforce per-student and admin authorization. Do not put
its database password, the Flyway password, or any Supabase secret key in
browser-visible `NEXT_PUBLIC_*` variables.

The role must remain `NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS`.
It must not own the application tables and must not receive access to
`flyway_schema_history`.

## New tables and future migrations

Any future public application table must have RLS enabled, an explicit policy
for `pathfinder_runtime`, and explicit CRUD grants for that role. Data API
roles must not receive grants by default. Review default privileges whenever
the role used to create migrations changes.
