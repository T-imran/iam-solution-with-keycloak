package com.era.ums.modules.roles.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Represents a single role assignment on a user — either direct or group-inherited.
 *
 * source distinguishes how the user received this role:
 *   DIRECT → assigned directly to the user via the user-role endpoint
 *   GROUP  → inherited through group membership
 *
 * groupName and groupId are only populated when source = GROUP.
 *
 * Example — direct:
 * {
 *   "roleId":    "role-uuid",
 *   "roleName":  "BRANCH_MANAGER",
 *   "clientId":  "client-uuid",
 *   "source":    "DIRECT",
 *   "groupName": null,
 *   "groupId":   null
 * }
 *
 * Example — group-inherited:
 * {
 *   "roleId":    "role-uuid",
 *   "roleName":  "BRANCH_MANAGER",
 *   "clientId":  "client-uuid",
 *   "source":    "GROUP",
 *   "groupName": "Dhaka Branch Managers",
 *   "groupId":   "group-uuid"
 * }
 */
@Getter
@Builder
public class UserRoleResponse {

    private String roleId;
    private String roleName;
    private String clientId;
    private RoleSource source;

    /**
     * Populated only when source = GROUP.
     * Null for direct assignments.
     */
    private String groupName;
    private String groupId;

    public enum RoleSource {
        DIRECT, GROUP
    }
}
