-- =====================================================
-- PathFinder - Student Academic Details
-- Migration: V7
-- =====================================================

ALTER TABLE student_profiles
    ADD COLUMN nic VARCHAR(12),
    ADD COLUMN school VARCHAR(200),
    ADD COLUMN al_exam_year SMALLINT;

-- Support both old and new Sri Lankan NIC formats.
ALTER TABLE student_profiles
    ADD CONSTRAINT chk_student_profiles_nic_format
    CHECK (
        nic IS NULL
        OR nic ~ '^[0-9]{9}[VvXx]$'
        OR nic ~ '^[0-9]{12}$'
    );

-- Validate the A/L examination year when provided.
ALTER TABLE student_profiles
    ADD CONSTRAINT chk_student_profiles_al_exam_year
    CHECK (
        al_exam_year IS NULL
        OR al_exam_year BETWEEN 2000 AND 2100
    );

-- Allow existing profiles to remain temporarily incomplete,
-- while preventing duplicate NIC values.
CREATE UNIQUE INDEX uq_student_profiles_nic
    ON student_profiles (UPPER(nic))
    WHERE nic IS NOT NULL;
