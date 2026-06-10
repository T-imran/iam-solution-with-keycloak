package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.modules.roles.dto.AssignPermissionsRequest;
import com.era.ums.modules.roles.dto.CreateRoleBundleRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
import com.era.ums.modules.roles.dto.RoleBundleResponse;
import com.era.ums.shared.exception.DuplicateResourceException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BundleService")
class BundleServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @InjectMocks
    private BundleService bundleService;

    private static final String CLIENT_UUID = "client-uuid-123";

    // ---------------------------------------------------------------
    // Fixtures
    // ---------------------------------------------------------------

    private KeycloakRoleRepresentation bundle(String name) {
        KeycloakRoleRepresentation r = new KeycloakRoleRepresentation();
        r.setId("role-uuid-" + name);
        r.setName(name);
        r.setDescription("Description for " + name);
        r.setComposite(true);
        r.setClientRole(true);
        r.setContainerId(CLIENT_UUID);
        return r;
    }

    private KeycloakRoleRepresentation permission(String name) {
        KeycloakRoleRepresentation r = new KeycloakRoleRepresentation();
        r.setId("role-uuid-" + name);
        r.setName(name);
        r.setDescription("Description for " + name);
        r.setComposite(false);
        r.setClientRole(true);
        r.setContainerId(CLIENT_UUID);
        return r;
    }

    private CreateRoleBundleRequest createRequest(String name) {
        CreateRoleBundleRequest req = mock(CreateRoleBundleRequest.class);
        when(req.getName()).thenReturn(name);
        when(req.getDescription()).thenReturn("Description for " + name);
        return req;
    }

    private AssignPermissionsRequest assignRequest(String... names) {
        AssignPermissionsRequest req = mock(AssignPermissionsRequest.class);
        when(req.getPermissionNames()).thenReturn(List.of(names));
        return req;
    }

    // ---------------------------------------------------------------
    // createBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should create bundle and return response with empty permissions")
    void shouldCreateBundle() {
        CreateRoleBundleRequest req = createRequest("LOAN_MANAGER");
        doNothing().when(keycloakSyncService)
                .createBundleRole(CLIENT_UUID, "LOAN_MANAGER", "Description for LOAN_MANAGER");
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));

        RoleBundleResponse response = bundleService.createBundle(CLIENT_UUID, req);

        assertThat(response.getName()).isEqualTo("LOAN_MANAGER");
        assertThat(response.getClientId()).isEqualTo(CLIENT_UUID);
        assertThat(response.getPermissions()).isEmpty();
        verify(keycloakSyncService)
                .createBundleRole(CLIENT_UUID, "LOAN_MANAGER", "Description for LOAN_MANAGER");
    }

    @Test
    @DisplayName("should throw DuplicateResourceException when bundle name already exists")
    void shouldThrowOnDuplicateBundle() {
        CreateRoleBundleRequest req = createRequest("LOAN_MANAGER");
        doThrow(new DuplicateResourceException("Role bundle already exists with name: LOAN_MANAGER"))
                .when(keycloakSyncService)
                .createBundleRole(CLIENT_UUID, "LOAN_MANAGER", "Description for LOAN_MANAGER");

        assertThatThrownBy(() -> bundleService.createBundle(CLIENT_UUID, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("LOAN_MANAGER");
    }

    // ---------------------------------------------------------------
    // listBundles
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should list only composite roles as bundles")
    void shouldListOnlyBundles() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID)).thenReturn(List.of(
                bundle("LOAN_MANAGER"),
                bundle("USER_ADMIN"),
                permission("USER_CREATE")   // non-composite — must be excluded
        ));
        when(keycloakSyncService.getRoleComposites(eq(CLIENT_UUID), any()))
                .thenReturn(List.of());

        PagedResponse<RoleBundleResponse> result =
                bundleService.listBundles(CLIENT_UUID, 0, 20);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(RoleBundleResponse::getName)
                .containsExactly("LOAN_MANAGER", "USER_ADMIN");
    }

    @Test
    @DisplayName("should include assigned permissions inside each bundle in list")
    void shouldIncludePermissionsInListResponse() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID))
                .thenReturn(List.of(bundle("LOAN_MANAGER")));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of(permission("LOAN_CREATE"), permission("LOAN_APPROVE")));

        PagedResponse<RoleBundleResponse> result =
                bundleService.listBundles(CLIENT_UUID, 0, 20);

        assertThat(result.getContent().get(0).getPermissions())
                .extracting(PermissionResponse::getName)
                .containsExactly("LOAN_CREATE", "LOAN_APPROVE");
    }

    @Test
    @DisplayName("should return correct pagination metadata for bundles")
    void shouldReturnCorrectPaginationForBundles() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID)).thenReturn(List.of(
                bundle("B1"), bundle("B2"), bundle("B3"), bundle("B4"), bundle("B5")
        ));
        when(keycloakSyncService.getRoleComposites(eq(CLIENT_UUID), any()))
                .thenReturn(List.of());

        PagedResponse<RoleBundleResponse> result =
                bundleService.listBundles(CLIENT_UUID, 0, 2);

        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.isLast()).isFalse();
    }

    // ---------------------------------------------------------------
    // getBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should return bundle with its permissions by name")
    void shouldGetBundleByName() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of(permission("LOAN_CREATE")));

        RoleBundleResponse response = bundleService.getBundle(CLIENT_UUID, "LOAN_MANAGER");

        assertThat(response.getName()).isEqualTo("LOAN_MANAGER");
        assertThat(response.getPermissions()).hasSize(1);
        assertThat(response.getPermissions().get(0).getName()).isEqualTo("LOAN_CREATE");
    }

    @Test
    @DisplayName("should return bundle even when composite is false (newly created, no permissions yet)")
    void shouldReturnBundleWhenCompositeIsFalse() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "MANAGER_BUNDLE"))
                .thenReturn(permission("MANAGER_BUNDLE")); // composite=false, as Keycloak returns it
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "MANAGER_BUNDLE"))
                .thenReturn(List.of());

        RoleBundleResponse response = bundleService.getBundle(CLIENT_UUID, "MANAGER_BUNDLE");

        assertThat(response.getName()).isEqualTo("MANAGER_BUNDLE");
        assertThat(response.getPermissions()).isEmpty();
    }

    // ---------------------------------------------------------------
    // deleteBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should delete bundle successfully")
    void shouldDeleteBundle() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of());
        doNothing().when(keycloakSyncService).deleteClientRole(CLIENT_UUID, "LOAN_MANAGER");

        bundleService.deleteBundle(CLIENT_UUID, "LOAN_MANAGER");

        verify(keycloakSyncService).deleteClientRole(CLIENT_UUID, "LOAN_MANAGER");
    }

    @Test
    @DisplayName("should throw when deleting a non-existent bundle")
    void shouldThrowWhenDeletingUnknownBundle() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "UNKNOWN"))
                .thenThrow(new ResourceNotFoundException("Bundle not found with name: UNKNOWN"));

        assertThatThrownBy(() -> bundleService.deleteBundle(CLIENT_UUID, "UNKNOWN"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(keycloakSyncService, never()).deleteClientRole(any(), any());
    }

    // ---------------------------------------------------------------
    // assignPermissions
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should assign permissions to bundle and return updated bundle")
    void shouldAssignPermissions() {
        AssignPermissionsRequest req = assignRequest("LOAN_CREATE", "LOAN_APPROVE");

        // getBundle calls (initial validate + final return)
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_CREATE"))
                .thenReturn(permission("LOAN_CREATE"));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_APPROVE"))
                .thenReturn(permission("LOAN_APPROVE"));
        doNothing().when(keycloakSyncService)
                .addRoleComposites(eq(CLIENT_UUID), eq("LOAN_MANAGER"), any());
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of(permission("LOAN_CREATE"), permission("LOAN_APPROVE")));

        RoleBundleResponse response =
                bundleService.assignPermissions(CLIENT_UUID, "LOAN_MANAGER", req);

        assertThat(response.getPermissions()).hasSize(2);
        verify(keycloakSyncService).addRoleComposites(eq(CLIENT_UUID), eq("LOAN_MANAGER"), any());
    }

    @Test
    @DisplayName("should throw when assigning a bundle name instead of a permission")
    void shouldThrowWhenAssigningBundleAsPermission() {
        AssignPermissionsRequest req = assignRequest("OTHER_BUNDLE");

        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of());
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "OTHER_BUNDLE"))
                .thenReturn(bundle("OTHER_BUNDLE"));  // composite — must be rejected

        assertThatThrownBy(() ->
                bundleService.assignPermissions(CLIENT_UUID, "LOAN_MANAGER", req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("role bundle");
    }

    // ---------------------------------------------------------------
    // removePermissionFromBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should remove a single permission from bundle")
    void shouldRemovePermissionFromBundle() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of(permission("LOAN_CREATE"), permission("LOAN_APPROVE")));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_CREATE"))
                .thenReturn(permission("LOAN_CREATE"));
        doNothing().when(keycloakSyncService)
                .removeRoleComposite(eq(CLIENT_UUID), eq("LOAN_MANAGER"), any());

        bundleService.removePermissionFromBundle(CLIENT_UUID, "LOAN_MANAGER", "LOAN_CREATE");

        verify(keycloakSyncService).removeRoleComposite(eq(CLIENT_UUID), eq("LOAN_MANAGER"), any());
    }

    @Test
    @DisplayName("should throw when removing a permission not assigned to the bundle")
    void shouldThrowWhenRemovingUnassignedPermission() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(bundle("LOAN_MANAGER"));
        when(keycloakSyncService.getRoleComposites(CLIENT_UUID, "LOAN_MANAGER"))
                .thenReturn(List.of(permission("LOAN_APPROVE")));  // LOAN_CREATE not in bundle
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "LOAN_CREATE"))
                .thenReturn(permission("LOAN_CREATE"));

        assertThatThrownBy(() ->
                bundleService.removePermissionFromBundle(CLIENT_UUID, "LOAN_MANAGER", "LOAN_CREATE"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("not assigned");

        verify(keycloakSyncService, never()).removeRoleComposite(any(), any(), any());
    }
}