CREATE TABLE IF NOT EXISTS otp_requests (
    id BIGSERIAL PRIMARY KEY,
    keycloak_user_id VARCHAR(64) NOT NULL,
    username VARCHAR(255) NOT NULL,
    identifier VARCHAR(255) NOT NULL,
    request_method VARCHAR(20) NOT NULL,
    otp_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    verified_at TIMESTAMP WITH TIME ZONE NULL,
    used_at TIMESTAMP WITH TIME ZONE NULL,
    verification_token VARCHAR(100) NULL,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_otp_requests_identifier_method_created
    ON otp_requests (identifier, request_method, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_otp_requests_verification_token
    ON otp_requests (verification_token);
