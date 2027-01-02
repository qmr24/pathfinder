-- PathFinder database access hardening.
-- The application uses Spring Boot JDBC and does not require browser access
-- to public-schema tables through the Supabase Data API.
--
-- This migration deliberately creates a login role without setting a password.
-- Provision its password through the Supabase dashboard before switching
-- DB_USERNAME/DB_PASSWORD to this role.

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_catalog.pg_roles WHERE rolname = 'pathfinder_runtime'
    ) THEN
        CREATE ROLE pathfinder_runtime
            LOGIN
            NOSUPERUSER
            NOCREATEDB
            NOCREATEROLE
            NOINHERIT
            NOBYPASSRLS;
    ELSE
        ALTER ROLE pathfinder_runtime
            LOGIN
            NOSUPERUSER
            NOCREATEDB
            NOCREATEROLE
            NOINHERIT
            NOBYPASSRLS;
    END IF;
END
$$;

-- Keep schema USAGE intact for normal Supabase project tooling. Table and
-- sequence privileges below are the actual Data API access boundary.
GRANT USAGE ON SCHEMA public TO pathfinder_runtime;

-- Remove existing Data API table privileges, including the privileged
-- service_role grant. PathFinder does not use Supabase client libraries
-- to access these application tables.
REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public
    FROM anon, authenticated, service_role;
REVOKE ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public
    FROM anon, authenticated, service_role;
-- Also remove any ACL granted through the inherited PUBLIC role.
REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public FROM PUBLIC;
REVOKE ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public FROM PUBLIC;

-- Prevent future objects created by Flyway's postgres migration account
-- from automatically becoming accessible through the Data API.
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    REVOKE ALL ON TABLES FROM anon, authenticated, service_role;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    REVOKE ALL ON SEQUENCES FROM anon, authenticated, service_role;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    REVOKE ALL ON TABLES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    REVOKE ALL ON SEQUENCES FROM PUBLIC;

-- Future tables and identity/serial sequences created by the migration
-- account must remain usable by the backend runtime, without exposing them
-- to Supabase API roles. Each future table still needs RLS enabled and an
-- explicit pathfinder_runtime policy in its own migration.
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO pathfinder_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
    GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO pathfinder_runtime;

-- Enable RLS on every PathFinder application table, including the two
-- attendance tables that already had RLS enabled.
ALTER TABLE public.flyway_schema_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.registration_reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.announcements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.examinations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.exam_bookings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.study_materials ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.examination_results ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.account_activation_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.subjects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_subjects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.monthly_assessments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.monthly_marks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance_records ENABLE ROW LEVEL SECURITY;

-- The trusted Spring Boot runtime role is the only non-owner role allowed
-- to access application data. Backend code continues to enforce the
-- individual student's/admin's authorization and row ownership.
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    public.users,
    public.student_profiles,
    public.registration_reviews,
    public.announcements,
    public.examinations,
    public.exam_bookings,
    public.study_materials,
    public.examination_results,
    public.account_activation_tokens,
    public.subjects,
    public.student_subjects,
    public.monthly_assessments,
    public.monthly_marks,
    public.attendance_sessions,
    public.attendance_records
TO pathfinder_runtime;

CREATE POLICY pathfinder_backend_access ON public.users
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.student_profiles
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.registration_reviews
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.announcements
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.examinations
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.exam_bookings
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.study_materials
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.examination_results
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.account_activation_tokens
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.subjects
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.student_subjects
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.monthly_assessments
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.monthly_marks
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.attendance_sessions
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);
CREATE POLICY pathfinder_backend_access ON public.attendance_records
    FOR ALL TO pathfinder_runtime USING (true) WITH CHECK (true);

-- flyway_schema_history is intentionally not granted to the runtime role.
-- The postgres migration account owns the tables and can continue running Flyway.
