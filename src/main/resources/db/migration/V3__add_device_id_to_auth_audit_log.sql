ALTER TABLE auth_audit_log ADD COLUMN device_id VARCHAR(255);

CREATE INDEX idx_audit_device ON auth_audit_log (keycloak_user_id, device_id);
