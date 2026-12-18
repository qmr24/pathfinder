-- =====================================================
-- PathFinder - Account Activation Tokens
-- Migration: V6
-- =====================================================

CREATE TABLE account_activation_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    revoked_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_activation_token_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

-- Improve token lookup and user-related queries
CREATE INDEX idx_activation_tokens_user_id
ON account_activation_tokens(user_id);

CREATE INDEX idx_activation_tokens_expires_at
ON account_activation_tokens(expires_at);
