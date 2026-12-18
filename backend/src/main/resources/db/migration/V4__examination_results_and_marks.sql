
-- =====================================================
-- PathFinder - Examination Results and Marks
-- Migration: V4
-- =====================================================

-- 1. Add maximum marks to examinations
ALTER TABLE examinations
ADD COLUMN max_marks INTEGER NOT NULL DEFAULT 100;

ALTER TABLE examinations
ADD CONSTRAINT chk_examination_max_marks
CHECK (max_marks > 0);


-- 2. Create examination results
CREATE TABLE examination_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    examination_id UUID NOT NULL
        REFERENCES examinations(id) ON DELETE CASCADE,

    student_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    marks_obtained NUMERIC(7,2) NOT NULL,

    grade VARCHAR(20),
    remarks TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    entered_by UUID NOT NULL
        REFERENCES users(id),

    published_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_examination_student_result
        UNIQUE (examination_id, student_id),

    CONSTRAINT chk_result_marks_non_negative
        CHECK (marks_obtained >= 0),

    CONSTRAINT chk_result_status
        CHECK (status IN ('DRAFT', 'PUBLISHED'))
);


-- 3. Indexes
CREATE INDEX idx_results_student
    ON examination_results(student_id);

CREATE INDEX idx_results_examination
    ON examination_results(examination_id);

CREATE INDEX idx_results_status
    ON examination_results(status);
