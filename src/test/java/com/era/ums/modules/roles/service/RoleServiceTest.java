package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.modules.roles.dto.CreatePermissionRequest;
import com.era.ums.modules.roles.dto.PermissionResponse;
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
@DisplayName("RoleService - Permissions")
class RoleServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @InjectMocks
    private RoleService roleService;

    private static final String CLIENT_UUID = "client-uuid-123";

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

    private KeycloakRoleRepresentation bundle(String name) {
        KeycloakRoleRepresentation r = permission(name);
        r.setComposite(true);
        return r;
    }

    private CreatePermissionRequest request(String name) {
        CreatePermissionRequest req = mock(CreatePermissionRequest.class);
        when(req.getName()).thenReturn(name);
        when(req.getDescription()).thenReturn("Description for " + name);
        return req;
    }

    // ---------------------------------------------------------------
    // createPermission
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should create permission and return response")
    void shouldCreatePermission() {
        CreatePermissionRequest req = request("USER_CREATE");
        doNothing().when(keycloakSyncService)
                .createClientRole(CLIENT_UUID, "USER_CREATE", "Description for USER_CREATE");
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "USER_CREATE"))
                .thenReturn(permission("USER_CREATE"));

        PermissionResponse response = roleService.createPermission(CLIENT_UUID, req);

        assertThat(response.getName()).isEqualTo("USER_CREATE");
        assertThat(response.getClientId()).isEqualTo(CLIENT_UUID);
        verify(keycloakSyncService).createClientRole(
                CLIENT_UUID, "USER_CREATE", "Description for USER_CREATE");
    }

    @Test
    @DisplayName("should throw DuplicateResourceException when permission already exists")
    void shouldThrowOnDuplicatePermission() {
        CreatePermissionRequest req = request("USER_CREATE");
        doThrow(new DuplicateResourceException("Permission already exists with name: USER_CREATE"))
                .when(keycloakSyncService)
                .createClientRole(CLIENT_UUID, "USER_CREATE", "Description for USER_CREATE");

        assertThatThrownBy(() -> roleService.createPermission(CLIENT_UUID, req))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("USER_CREATE");
    }

    // ---------------------------------------------------------------
    // listPermissions
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should list only non-composite roles as permissions")
    void shouldListOnlyPermissions() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID)).thenReturn(List.of(
                permission("USER_CREATE"),
                permission("USER_VIEW"),
                bundle("MANAGER")        // composite — must be excluded
        ));

        PagedResponse<PermissionResponse> result =
                roleService.listPermissions(CLIENT_UUID, 0, 20);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(PermissionResponse::getName)
                .containsExactly("USER_CREATE", "USER_VIEW");
    }

    @Test
    @DisplayName("should return correct pagination metadata")
    void shouldReturnCorrectPagination() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID)).thenReturn(List.of(
                permission("P1"), permission("P2"), permission("P3"),
                permission("P4"), permission("P5")
        ));

        PagedResponse<PermissionResponse> result =
                roleService.listPermissions(CLIENT_UUID, 0, 2);

        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.isLast()).isFalse();
    }

    @Test
    @DisplayName("should return empty when no permissions exist")
    void shouldReturnEmptyWhenNoPermissions() {
        when(keycloakSyncService.listClientRoles(CLIENT_UUID)).thenReturn(List.of());

        PagedResponse<PermissionResponse> result =
                roleService.listPermissions(CLIENT_UUID, 0, 20);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    // ---------------------------------------------------------------
    // getPermission
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should return permission by name")
    void shouldGetPermissionByName() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "USER_CREATE"))
                .thenReturn(permission("USER_CREATE"));

        PermissionResponse response = roleService.getPermission(CLIENT_UUID, "USER_CREATE");

        assertThat(response.getName()).isEqualTo("USER_CREATE");
    }

    @Test
    @DisplayName("should throw when name belongs to a bundle not a permission")
    void shouldThrowWhenNameIsBundle() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "MANAGER"))
                .thenReturn(bundle("MANAGER"));

        assertThatThrownBy(() -> roleService.getPermission(CLIENT_UUID, "MANAGER"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("role bundle");
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException for unknown permission")
    void shouldThrowForUnknownPermission() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "UNKNOWN"))
                .thenThrow(new ResourceNotFoundException(
                        "Permission not found with name: UNKNOWN"));

        assertThatThrownBy(() -> roleService.getPermission(CLIENT_UUID, "UNKNOWN"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("UNKNOWN");
    }

    // ---------------------------------------------------------------
    // deletePermission
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should delete permission successfully")
    void shouldDeletePermission() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "USER_CREATE"))
                .thenReturn(permission("USER_CREATE"));
        doNothing().when(keycloakSyncService)
                .deleteClientRole(CLIENT_UUID, "USER_CREATE");

        roleService.deletePermission(CLIENT_UUID, "USER_CREATE");

        verify(keycloakSyncService).deleteClientRole(CLIENT_UUID, "USER_CREATE");
    }

    @Test
    @DisplayName("should not delete if permission does not exist")
    void shouldNotDeleteIfNotFound() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "UNKNOWN"))
                .thenThrow(new ResourceNotFoundException(
                        "Permission not found with name: UNKNOWN"));

        assertThatThrownBy(() -> roleService.deletePermission(CLIENT_UUID, "UNKNOWN"))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(keycloakSyncService, never()).deleteClientRole(any(), any());
    }

    @Test
    @DisplayName("should not delete if name belongs to a bundle")
    void shouldNotDeleteBundle() {
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "MANAGER"))
                .thenReturn(bundle("MANAGER"));

        assertThatThrownBy(() -> roleService.deletePermission(CLIENT_UUID, "MANAGER"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(keycloakSyncService, never()).deleteClientRole(any(), any());
    }
}
