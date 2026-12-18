
-- =====================================================
-- PathFinder - Announcement Expiry and Updates
-- Migration: V5
-- =====================================================

-- 1. Add expiry timestamp
ALTER TABLE announcements
ADD COLUMN expires_at TIMESTAMPTZ;

-- 2. Add last updated timestamp
ALTER TABLE announcements
ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- 3. Validate expiry date
ALTER TABLE announcements
ADD CONSTRAINT chk_announcement_expiry
CHECK (
    expires_at IS NULL
    OR expires_at > COALESCE(published_at, created_at)
);

-- 4. Improve published announcement queries
CREATE INDEX idx_announcements_published_at
ON announcements(published_at DESC)
WHERE is_published = TRUE;
