-- =====================================================
-- PathFinder - Audience targeting
-- Migration: V10
--
-- Adds who may see a study resource, examination or monthly assessment.
-- Additive only: no rows are removed or rewritten. Existing rows keep the
-- visibility they had: resources and examinations for all students, monthly
-- assessments for everyone studying their subject.
-- =====================================================

ALTER TABLE study_materials
    ADD COLUMN subject_id UUID REFERENCES subjects(id) ON DELETE RESTRICT,
    ADD COLUMN audience VARCHAR(20) NOT NULL DEFAULT 'ALL',
    ADD COLUMN target_batch_year SMALLINT;

ALTER TABLE examinations
    ADD COLUMN subject_id UUID REFERENCES subjects(id) ON DELETE RESTRICT,
    ADD COLUMN audience VARCHAR(20) NOT NULL DEFAULT 'ALL',
    ADD COLUMN target_batch_year SMALLINT;

ALTER TABLE monthly_assessments
    ADD COLUMN audience VARCHAR(20) NOT NULL DEFAULT 'SUBJECT',
    ADD COLUMN target_batch_year SMALLINT;

ALTER TABLE study_materials ADD CONSTRAINT chk_study_material_audience CHECK (
    (audience = 'ALL' AND target_batch_year IS NULL AND subject_id IS NULL)
    OR (audience = 'BATCH' AND target_batch_year IS NOT NULL AND subject_id IS NULL)
    OR (audience = 'SUBJECT_BATCH' AND target_batch_year IS NOT NULL AND subject_id IS NOT NULL)
    OR (audience = 'SUBJECT' AND target_batch_year IS NULL AND subject_id IS NOT NULL));

ALTER TABLE examinations ADD CONSTRAINT chk_examination_audience CHECK (
    (audience = 'ALL' AND target_batch_year IS NULL AND subject_id IS NULL)
    OR (audience = 'BATCH' AND target_batch_year IS NOT NULL AND subject_id IS NULL)
    OR (audience = 'SUBJECT_BATCH' AND target_batch_year IS NOT NULL AND subject_id IS NOT NULL)
    OR (audience = 'SUBJECT' AND target_batch_year IS NULL AND subject_id IS NOT NULL));

ALTER TABLE monthly_assessments ADD CONSTRAINT chk_monthly_assessment_audience CHECK (
    (audience IN ('ALL', 'SUBJECT') AND target_batch_year IS NULL)
    OR (audience IN ('BATCH', 'SUBJECT_BATCH') AND target_batch_year IS NOT NULL));

ALTER TABLE study_materials ADD CONSTRAINT chk_study_material_batch
    CHECK (target_batch_year BETWEEN 2000 AND 2100);
ALTER TABLE examinations ADD CONSTRAINT chk_examination_batch
    CHECK (target_batch_year BETWEEN 2000 AND 2100);
ALTER TABLE monthly_assessments ADD CONSTRAINT chk_monthly_assessment_batch
    CHECK (target_batch_year BETWEEN 2000 AND 2100);

-- Two batches may each have "assessment 1" for the same subject and month.
ALTER TABLE monthly_assessments DROP CONSTRAINT uq_monthly_assessment;
CREATE UNIQUE INDEX uq_monthly_assessment_batch ON monthly_assessments
    (subject_id, assessment_year, assessment_month, assessment_number, target_batch_year)
    WHERE target_batch_year IS NOT NULL;
CREATE UNIQUE INDEX uq_monthly_assessment_unbatched ON monthly_assessments
    (subject_id, assessment_year, assessment_month, assessment_number)
    WHERE target_batch_year IS NULL;

CREATE INDEX idx_study_materials_subject ON study_materials(subject_id);
CREATE INDEX idx_examinations_subject ON examinations(subject_id);
