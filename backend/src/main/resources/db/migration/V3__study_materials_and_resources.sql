
-- =====================================================
-- PathFinder - Study Materials and Resources
-- Migration: V3
-- =====================================================

CREATE TABLE study_materials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    title VARCHAR(200) NOT NULL,
    description TEXT,

    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,

    category VARCHAR(100),

    is_published BOOLEAN NOT NULL DEFAULT FALSE,

    uploaded_by UUID NOT NULL REFERENCES users(id),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_study_material_file_size
        CHECK (file_size > 0)
);

CREATE INDEX idx_study_materials_published
    ON study_materials(is_published);

CREATE INDEX idx_study_materials_category
    ON study_materials(category);

CREATE INDEX idx_study_materials_created_at
    ON study_materials(created_at);
