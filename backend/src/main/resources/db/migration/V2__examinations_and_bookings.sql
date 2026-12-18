
-- =====================================================
-- PathFinder - Examinations and Exam Bookings
-- Migration: V2
-- =====================================================

-- 1. Examinations
CREATE TABLE examinations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    title VARCHAR(200) NOT NULL,
    description TEXT,

    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,

    venue VARCHAR(255) NOT NULL,
    capacity INTEGER NOT NULL,

    booking_opens_at TIMESTAMPTZ,
    booking_closes_at TIMESTAMPTZ,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_examination_dates
        CHECK (ends_at > starts_at),

    CONSTRAINT chk_examination_capacity
        CHECK (capacity > 0),

    CONSTRAINT chk_examination_booking_window
        CHECK (
            booking_opens_at IS NULL
            OR booking_closes_at IS NULL
            OR booking_closes_at > booking_opens_at
        ),

    CONSTRAINT chk_examination_status
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED', 'COMPLETED'))
);

-- 2. Exam Bookings
CREATE TABLE exam_bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    examination_id UUID NOT NULL
        REFERENCES examinations(id) ON DELETE CASCADE,

    student_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    status VARCHAR(20) NOT NULL DEFAULT 'BOOKED',

    booked_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_exam_student_booking
        UNIQUE (examination_id, student_id),

    CONSTRAINT chk_exam_booking_status
        CHECK (status IN ('BOOKED', 'CANCELLED', 'ATTENDED', 'ABSENT'))
);

-- 3. Indexes
CREATE INDEX idx_examinations_status
    ON examinations(status);

CREATE INDEX idx_examinations_starts_at
    ON examinations(starts_at);

CREATE INDEX idx_exam_bookings_student
    ON exam_bookings(student_id);

CREATE INDEX idx_exam_bookings_examination
    ON exam_bookings(examination_id);

CREATE INDEX idx_exam_bookings_status
    ON exam_bookings(status);
