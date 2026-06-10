package com.era.ums.modules.roles.dto;


import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Represents a group returned to the API surface.
 *
 * memberCount is included in single GET — derived from a separate
 * Keycloak members call. In list responses this is omitted (0)
 * to avoid N+1 calls for every group in the list.
 *
 * assignedRoles contains the role bundles (composite client roles)
 * currently mapped to this group, across all clients.
 *
 * Example:
 * {
 *   "id":           "group-uuid",
 *   "name":         "Dhaka Branch Managers",
 *   "path":         "/Dhaka Branch Managers",
 *   "assignedRoles": [ { "id": "...", "name": "BRANCH_MANAGER", ... } ],
 *   "memberCount":  12
 * }
 */
@Getter
@Builder
public class GroupResponse {

    private String id;
    private String name;
    private String path;

    /**
     * Role bundles currently assigned to this group.
     * Each entry is a RoleBundleResponse with its permissions inline.
     */
    private List<RoleBundleResponse> assignedRoles;

    /**
     * Number of users in this group.
     * Only populated on single GET — 0 in list responses.
     */
    private int memberCount;
}
