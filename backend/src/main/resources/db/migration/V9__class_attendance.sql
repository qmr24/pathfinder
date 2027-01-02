-- =====================================================
-- PathFinder - Class attendance
-- Migration: V9
-- =====================================================

CREATE TABLE attendance_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    subject_id UUID NOT NULL
        REFERENCES subjects(id) ON DELETE RESTRICT,

    session_date DATE NOT NULL,
    title VARCHAR(200) NOT NULL,

    created_by UUID NOT NULL
        REFERENCES users(id),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_attendance_session
        UNIQUE (subject_id, session_date, title)
);

CREATE TABLE attendance_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    session_id UUID NOT NULL
        REFERENCES attendance_sessions(id) ON DELETE CASCADE,

    student_profile_id UUID NOT NULL
        REFERENCES student_profiles(id) ON DELETE RESTRICT,

    status VARCHAR(20) NOT NULL,

    marked_by UUID NOT NULL
        REFERENCES users(id),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_attendance_record
        UNIQUE (session_id, student_profile_id),

    CONSTRAINT chk_attendance_status
        CHECK (status IN ('PRESENT', 'LATE', 'ABSENT', 'EXCUSED'))
);

CREATE INDEX idx_attendance_records_student
    ON attendance_records(student_profile_id);

-- Only the application reads these tables. Keep them closed to Supabase's Data API roles:
-- row level security with no policies, and no table privileges. The table owner (the
-- application's database user) is not affected.
ALTER TABLE attendance_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE attendance_records ENABLE ROW LEVEL SECURITY;

DO $$
DECLARE
    api_role TEXT;
BEGIN
    FOREACH api_role IN ARRAY ARRAY['anon', 'authenticated'] LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = api_role) THEN
            EXECUTE format('REVOKE ALL ON TABLE attendance_sessions, attendance_records FROM %I', api_role);
        END IF;
    END LOOP;
END $$;
