-- Read-only checks of a PathFinder database after migrations V1–V11.
-- Runs inside a read-only transaction and changes nothing.
--   psql "<connection string>" -f scripts/verify_database.sql
BEGIN TRANSACTION READ ONLY;

\echo '1. Migration history (expect versions 1-11, all successful)'
SELECT version, description, checksum, success FROM public.flyway_schema_history ORDER BY installed_rank;

\echo '2. Tables without row level security (expect no rows)'
SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'public' AND c.relkind IN ('r','p') AND NOT c.relrowsecurity ORDER BY 1;

\echo '3. Privileges still held by Supabase API roles (expect no rows)'
SELECT r.rolname, c.relname FROM pg_roles r CROSS JOIN pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE r.rolname IN ('anon','authenticated','service_role') AND n.nspname = 'public'
  AND c.relkind IN ('r','p','v','m')
  AND has_table_privilege(r.oid, c.oid, 'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')
ORDER BY 1, 2;

\echo '4. Functions the anonymous roles can execute (review any row)'
SELECT p.proname, p.prosecdef AS security_definer FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
WHERE n.nspname = 'public' AND (has_function_privilege('anon', p.oid, 'EXECUTE')
  OR has_function_privilege('authenticated', p.oid, 'EXECUTE'));

\echo '5. Runtime role (expect every flag false)'
SELECT rolname, rolsuper, rolcreatedb, rolcreaterole, rolbypassrls FROM pg_roles WHERE rolname = 'pathfinder_runtime';

\echo '6. Row counts (compare before and after a release)'
SELECT 'users' AS table_name, count(*) FROM public.users
UNION ALL SELECT 'student_profiles', count(*) FROM public.student_profiles
UNION ALL SELECT 'exam_bookings', count(*) FROM public.exam_bookings
UNION ALL SELECT 'monthly_marks', count(*) FROM public.monthly_marks
UNION ALL SELECT 'examination_results', count(*) FROM public.examination_results
UNION ALL SELECT 'attendance_sessions', count(*) FROM public.attendance_sessions
UNION ALL SELECT 'attendance_records', count(*) FROM public.attendance_records;

ROLLBACK;
