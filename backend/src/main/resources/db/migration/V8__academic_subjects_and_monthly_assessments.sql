-- =====================================================
-- PathFinder - Academic Subjects and Monthly Assessments
-- Migration: V8
-- =====================================================

-- 1. Subjects
CREATE TABLE subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    code VARCHAR(20) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_subjects_code UNIQUE (code)
);

CREATE INDEX idx_subjects_active
    ON subjects(is_active);


-- 2. Student subject enrolments
CREATE TABLE student_subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    student_profile_id UUID NOT NULL
        REFERENCES student_profiles(id) ON DELETE RESTRICT,

    subject_id UUID NOT NULL
        REFERENCES subjects(id) ON DELETE RESTRICT,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_student_subject
        UNIQUE (student_profile_id, subject_id)
);

CREATE INDEX idx_student_subjects_student
    ON student_subjects(student_profile_id);

CREATE INDEX idx_student_subjects_subject
    ON student_subjects(subject_id);


-- 3. Monthly assessments
CREATE TABLE monthly_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    subject_id UUID NOT NULL
        REFERENCES subjects(id) ON DELETE RESTRICT,

    title VARCHAR(200) NOT NULL,

    assessment_year SMALLINT NOT NULL,
    assessment_month SMALLINT NOT NULL,
    assessment_number SMALLINT NOT NULL,

    max_marks INTEGER NOT NULL,

    assessment_date DATE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_monthly_assessment
        UNIQUE (
            subject_id,
            assessment_year,
            assessment_month,
            assessment_number
        ),

    CONSTRAINT chk_monthly_assessment_year
        CHECK (assessment_year BETWEEN 2000 AND 2100),

    CONSTRAINT chk_monthly_assessment_month
        CHECK (assessment_month BETWEEN 1 AND 12),

    CONSTRAINT chk_monthly_assessment_number
        CHECK (assessment_number > 0),

    CONSTRAINT chk_monthly_assessment_max_marks
        CHECK (max_marks > 0)
);

CREATE INDEX idx_monthly_assessments_subject
    ON monthly_assessments(subject_id);

CREATE INDEX idx_monthly_assessments_period
    ON monthly_assessments(assessment_year, assessment_month);


-- 4. Monthly marks
CREATE TABLE monthly_marks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    student_profile_id UUID NOT NULL
        REFERENCES student_profiles(id) ON DELETE RESTRICT,

    assessment_id UUID NOT NULL
        REFERENCES monthly_assessments(id) ON DELETE RESTRICT,

    marks_obtained NUMERIC(7,2) NOT NULL,

    grade VARCHAR(20),
    remarks TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    entered_by UUID NOT NULL
        REFERENCES users(id),

    published_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_monthly_mark_student_assessment
        UNIQUE (student_profile_id, assessment_id),

    CONSTRAINT chk_monthly_marks_non_negative
        CHECK (marks_obtained >= 0),

    CONSTRAINT chk_monthly_marks_status
        CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_monthly_marks_student
    ON monthly_marks(student_profile_id);

CREATE INDEX idx_monthly_marks_assessment
    ON monthly_marks(assessment_id);

CREATE INDEX idx_monthly_marks_status
    ON monthly_marks(status);
