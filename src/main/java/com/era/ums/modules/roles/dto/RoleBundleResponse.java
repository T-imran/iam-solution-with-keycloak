package com.era.ums.modules.roles.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Represents a role bundle (composite client role) returned to the API surface.
 * A bundle is only meaningful through the permissions it contains —
 * so the assigned permissions are always included inline.
 *
 * Example:
 * {
 *   "id": "role-uuid",
 *   "name": "LOAN_MANAGER",
 *   "description": "All permissions for loan management",
 *   "clientId": "client-uuid-123",
 *   "permissions": [
 *     { "id": "...", "name": "LOAN_CREATE", ... },
 *     { "id": "...", "name": "LOAN_APPROVE", ... }
 *   ]
 * }
 */
@Getter
@Builder
public class RoleBundleResponse {

    private String id;
    private String name;
    private String description;
    private String clientId;

    /**
     * The permissions (non-composite client roles) assigned to this bundle.
     * Empty list means the bundle exists but has no permissions assigned yet.
     */
    private List<PermissionResponse> permissions;
}
