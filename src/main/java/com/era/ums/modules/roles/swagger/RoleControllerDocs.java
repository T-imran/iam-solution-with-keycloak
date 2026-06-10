package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.CreatePermissionRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Permission Management", description = "Back-office administrative APIs for defining, provisioning, and tracking non-composite client-level granular permission keys.")
@SecurityRequirement(name = "bearerAuth")
public interface RoleControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/roles/clients/{clientUuid}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create granular client permission",
            description = """
                    Provisions a new fine-grained, non-composite action flag (leaf role) under the scope of a designated client application.
                    
                    **Validation Rules:**
                    - The permission name identifier must follow consistent uppercase and snake-case formatting (e.g., `USER_VIEW`).
                    - Duplicate permission allocations inside the same client scope boundary will trigger a data conflict error.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Granular permission key successfully provisioned inside the target client",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Permission created successfully",
                                      "data": {
                                        "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "name": "USER_VIEW",
                                        "description": "Allows viewing administrative user rosters and detailed profiles",
                                        "clientUuid": "ums-admin-client-uuid-string"
                                      },
                                      "timestamp": "2026-06-10T05:22:11.104Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload constraints or format validations failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid bearer authorization token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied — Sufficient administrative execution clearance missing"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict — Resource name mapping already exists within the targeted client context")
    })
    ResponseEntity<ApiResponse<PermissionResponse>> createPermission(
            @Parameter(description = "Unique platform tracking identifier UUID of the target application client", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Valid @RequestBody CreatePermissionRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/roles/clients/{clientUuid}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List paginated client permissions",
            description = """
                    Fetches a structured, paginated collection list containing all granular permissions mapped exclusively under the identified client context.
                    
                    **Access Rule:** Authorized access restricted to administrative roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Client permission summary collection compiled successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                            "name": "USER_VIEW",
                                            "description": "Allows viewing administrative user rosters and detailed profiles",
                                            "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                          },
                                          {
                                            "id": "f8e7d6c5-b4a3-2109-8765-4321fedcba98",
                                            "name": "USER_CREATE",
                                            "description": "Allows provisioning fresh system account provisions",
                                            "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 2,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-10T05:25:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authorization signature verification failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied")
    })
    ResponseEntity<ApiResponse<PagedResponse<PermissionResponse>>> listPermissions(
            @Parameter(description = "Unique identifier UUID of the targeted application client", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/roles/clients/{clientUuid}/permissions/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Fetch explicit permission details",
            description = """
                    Inspects and yields the complete baseline metadata model mapping configuration for a unique permission element searched by name.
                    
                    **Access Rule:** Authorized access restricted to administrative roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Target permission definition metadata resolved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "name": "USER_VIEW",
                                        "description": "Allows viewing administrative user rosters and detailed profiles",
                                        "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                      },
                                      "timestamp": "2026-06-10T05:30:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target permission key string or client scope resource context not found")
    })
    ResponseEntity<ApiResponse<PermissionResponse>> getPermission(
            @Parameter(description = "Unique platform registration identifier UUID of the client application context", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the permission element", example = "USER_VIEW", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/roles/clients/{clientUuid}/permissions/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Evict granular client permission",
            description = """
                    Deletes and tears down a targeted non-composite role permission setting configuration permanently.
                    
                    **Warning Context:** - Executing this endpoint drops the action key mapping globally. 
                    - Any group composite mappings or inherited structural tokens evaluating this exact phrase string will immediately lose access references.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Granular leaf permission string unlinked and dropped cleanly from core repository structures",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Permission deleted successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T05:35:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target client context mapping or permission identity resource link context not found")
    })
    ResponseEntity<ApiResponse<String>> deletePermission(
            @Parameter(description = "Unique platform tracking identifier UUID of the client application context", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the permission target to evict", example = "USER_VIEW", required = true)
            @PathVariable String name);
}
