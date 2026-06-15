CREATE TABLE auth_audit_log (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type       VARCHAR(50)  NOT NULL,
    username         VARCHAR(255),
    keycloak_user_id VARCHAR(255),
    client_id        VARCHAR(255),
    ip_address       VARCHAR(45),
    user_agent       VARCHAR(500),
    failure_reason   VARCHAR(100),
    event_time       TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_username      ON auth_audit_log (username);
CREATE INDEX idx_audit_kc_user_id    ON auth_audit_log (keycloak_user_id);
CREATE INDEX idx_audit_event_time    ON auth_audit_log (event_time DESC);
CREATE INDEX idx_audit_event_type    ON auth_audit_log (event_type);
