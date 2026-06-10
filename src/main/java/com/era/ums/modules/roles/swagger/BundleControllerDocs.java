package com.era.ums.modules.roles.swagger;

import com.era.ums.modules.roles.dto.AssignPermissionsRequest;
import com.era.ums.modules.roles.dto.CreateRoleBundleRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.dto.RoleBundleResponse;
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

import java.util.List;

@Tag(name = "Role Bundle Management", description = "Back-office administrative APIs for defining, structuring, and composing composite structural role bundles mapping multiple leaf permissions.")
@SecurityRequirement(name = "bearerAuth")
public interface BundleControllerDocs {

    // =========================================================================
    // SECTION 1 — Bundle CRUD
    // =========================================================================

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/roles/clients/{clientUuid}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create functional composite role bundle",
            description = """
                    Provisions a new composite structural grouping container (parent role) under the designated application client's perimeter.
                    
                    **Validation Rules:**
                    - The group bundle identifier tag name must follow strict operational naming schemas (e.g., `BRANCH_MANAGER`).
                    
                    **Access Rule:** Authorized access restricted to administrative configuration roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Composite role group bundle container mapped successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Role bundle created successfully",
                                      "data": {
                                        "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                        "name": "BRANCH_MANAGER",
                                        "description": "Composite structural container wrapping baseline administrative task keys",
                                        "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                      },
                                      "timestamp": "2026-06-10T06:10:00.124Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload validation rules execution failure"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid bearer token credentials block"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Sufficient administrative access privileges missing")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> createBundle(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Valid @RequestBody CreateRoleBundleRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/roles/clients/{clientUuid}/roles
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List paginated client composite bundles",
            description = """
                    Compiles a sorted summary tracking roster containing all parent structural roles configured inside the targeted client workspace scope.
                    
                    **Access Rule:** Authorized access restricted to administrative roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Composite bundle roster generated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                            "name": "BRANCH_MANAGER",
                                            "description": "Composite structural container wrapping baseline administrative task keys",
                                            "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-10T06:12:00.000Z"
                                    }
                                    """)
                    )
            )
    })
    ResponseEntity<ApiResponse<PagedResponse<RoleBundleResponse>>> listBundles(
            @Parameter(description = "Target client context resource UUID pointer", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/roles/clients/{clientUuid}/roles/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Fetch explicit role bundle snapshot",
            description = """
                    Inspects and yields the precise underlying structural summary config profile for a singular bundle key referenced by name.
                    
                    **Access Rule:** Authorized access restricted to administrative roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Target composite profile snapshot data block localized successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                        "name": "BRANCH_MANAGER",
                                        "description": "Composite structural container wrapping baseline administrative task keys",
                                        "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                      },
                                      "timestamp": "2026-06-10T06:15:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target resource string or client context identifier not found")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> getBundle(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the composite target", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/roles/clients/{clientUuid}/roles/{name}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Evict composite role bundle context",
            description = """
                    Deletes an identified parent bundle mapping framework configurations permanently. 
                    
                    **System Impact Behavior:**
                    - Children permission flags assigned within this envelope structure are untouched.
                    - Inherited mapping groups mapping this specific string token header will instantly face token validation drops across execution parameters.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Composite role context deleted successfully from internal configurations",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Role bundle deleted successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T06:18:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target tracking key paths not found context parameters references")
    })
    ResponseEntity<ApiResponse<String>> deleteBundle(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the composite target to evict", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);


    // =========================================================================
    // SECTION 2 — Permission Composition
    // =========================================================================

    // -------------------------------------------------------------------------
    // API 5 — POST /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Compose and assign granular permissions to bundle",
            description = """
                    Composes a matrix link attaching multiple granular, fine-grained leaf action permissions into an identified composite role bundle.
                    
                    **Behavior Rules:**
                    - Receiving duplicate permission assignments already residing inside the structural collection envelope will execute safely without overriding state values.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration assignment roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Granular action rights assigned inside the composite tree successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Permissions assigned successfully",
                                      "data": {
                                        "id": "b5c6d7e8-f9a0-1b2c-3d4e-5f6a7b8c9d0e",
                                        "name": "BRANCH_MANAGER",
                                        "description": "Composite structural container wrapping baseline administrative task keys",
                                        "clientUuid": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d"
                                      },
                                      "timestamp": "2026-06-10T06:22:00.152Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target composite path or target assigned list metadata keys missing mapping indicators")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> assignPermissions(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the parent composite role bundle", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name,
            @Valid @RequestBody AssignPermissionsRequest request);

    // -------------------------------------------------------------------------
    // API 6 — GET /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List all internal permissions contained inside bundle",
            description = """
                    Inspects a composite parent role container configuration and yields a flat list summary of its compiled leaf permission components.
                    
                    **Access Rule:** Authorized access restricted to administrative roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Flat collection list of active child permissions returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": [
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
                                      "timestamp": "2026-06-10T06:25:00.000Z"
                                    }
                                    """)
                    )
            )
    })
    ResponseEntity<ApiResponse<List<PermissionResponse>>> listBundlePermissions(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the parent bundle to inspect", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name);

    // -------------------------------------------------------------------------
    // API 7 — DELETE /api/v1/roles/clients/{clientUuid}/roles/{name}/permissions/{permissionName}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Unassign and sever granular permission link from bundle",
            description = """
                    Breaks an isolated validation link between an explicit child leaf permission entry and its composite parent wrapper block.
                    
                    **System Scope Context:**
                    - The unassigned permission role string remains intact inside the core platform ecosystem repository.
                    - It is only dropped out from the composition inheritance layout of this specific target bundle block.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration assignment roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Granular leaf permission unlinked from target bundle context matrix map successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Permission removed from bundle successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T06:30:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target composite path, target child permission name, or validation link context not found")
    })
    ResponseEntity<ApiResponse<RoleBundleResponse>> removePermission(
            @Parameter(description = "Target identification directory string key", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d", required = true)
            @PathVariable String clientUuid,
            @Parameter(description = "Strict textual unique name reference key of the parent composite bundle", example = "BRANCH_MANAGER", required = true)
            @PathVariable String name,
            @Parameter(description = "Strict textual name string of the leaf permission target context to detach", example = "USER_VIEW", required = true)
            @PathVariable String permissionName);
}
