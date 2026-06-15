package com.era.ums.modules.roles.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakGroupRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.roles.dto.*;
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
import java.util.Map;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("GroupService")
class GroupServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @InjectMocks
    private GroupService groupService;

    private static final String GROUP_ID = "group-uuid-123";
    private static final String CLIENT_UUID = "client-uuid-456";

    // ---------------------------------------------------------------
    // Fixtures
    // ---------------------------------------------------------------

    private KeycloakGroupRepresentation group(String name) {
        KeycloakGroupRepresentation g = new KeycloakGroupRepresentation();
        g.setId(GROUP_ID);
        g.setName(name);
        g.setPath("/" + name);
        g.setClientRoles(Map.of());
        g.setRealmRoles(List.of());
        g.setSubGroups(List.of());
        return g;
    }

    private KeycloakGroupRepresentation groupWithRoles(String name, String clientId,
                                                       String... roleNames) {
        KeycloakGroupRepresentation g = group(name);
        g.setClientRoles(Map.of(clientId, List.of(roleNames)));
        return g;
    }

    private KeycloakRoleRepresentation bundle(String name) {
        KeycloakRoleRepresentation r = new KeycloakRoleRepresentation();
        r.setId("role-uuid-" + name);
        r.setName(name);
        r.setComposite(true);
        r.setClientRole(true);
        r.setContainerId(CLIENT_UUID);
        return r;
    }

    private KeycloakUserRepresentation user(String username) {
        KeycloakUserRepresentation u = new KeycloakUserRepresentation();
        u.setId("user-uuid-" + username);
        u.setUsername(username);
        u.setEmail(username + "@example.com");
        u.setFirstName(username);
        u.setLastName("Test");
        u.setEnabled(true);
        return u;
    }

    private CreateGroupRequest createRequest(String name, String description) {
        CreateGroupRequest req = mock(CreateGroupRequest.class);
        when(req.getName()).thenReturn(name);
        when(req.getDescription()).thenReturn(description);
        return req;
    }

    private AssignRoleBundleRequest assignRequest(String clientUuid, String roleName) {
        AssignRoleBundleRequest req = mock(AssignRoleBundleRequest.class);
        when(req.getClientUuid()).thenReturn(clientUuid);
        when(req.getRoleName()).thenReturn(roleName);
        return req;
    }

    private AddGroupMemberRequest memberRequest(String keycloakId) {
        AddGroupMemberRequest req = mock(AddGroupMemberRequest.class);
        when(req.getUserID()).thenReturn(keycloakId);
        return req;
    }

    // ---------------------------------------------------------------
    // createGroup
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should create group and return response")
    void shouldCreateGroup() {
        doNothing().when(keycloakSyncService).createGroup("Dhaka Branch Managers", "Dhaka Branch Managers");
        when(keycloakSyncService.listGroups())
                .thenReturn(List.of(group("Dhaka Branch Managers")));

        GroupResponse response = groupService.createGroup(createRequest("Dhaka Branch Managers","Dhaka Branch Managers"));

        assertThat(response.getName()).isEqualTo("Dhaka Branch Managers");
        assertThat(response.getId()).isEqualTo(GROUP_ID);
        verify(keycloakSyncService).createGroup("Dhaka Branch Managers", "Dhaka Branch Managers");
    }

    @Test
    @DisplayName("should throw DuplicateResourceException when group name already exists")
    void shouldThrowOnDuplicateGroup() {
        doThrow(new DuplicateResourceException("Group already exists with name: Dhaka Branch Managers"))
                .when(keycloakSyncService).createGroup("Dhaka Branch Managers", "Dhaka Branch Managers");

        assertThatThrownBy(() -> groupService.createGroup(createRequest("Dhaka Branch Managers", "Dhaka Branch Managers")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Dhaka Branch Managers");
    }

    // ---------------------------------------------------------------
    // listGroups
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should list groups with pagination")
    void shouldListGroups() {
        when(keycloakSyncService.listGroups()).thenReturn(List.of(
                group("Group A"), group("Group B"), group("Group C")
        ));

        PagedResponse<GroupResponse> result = groupService.listGroups(0, 2);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.isLast()).isFalse();
    }

    @Test
    @DisplayName("should return empty list when no groups exist")
    void shouldReturnEmptyGroupList() {
        when(keycloakSyncService.listGroups()).thenReturn(List.of());

        PagedResponse<GroupResponse> result = groupService.listGroups(0, 20);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    // ---------------------------------------------------------------
    // getGroup
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should return group with assigned roles and member count")
    void shouldGetGroupWithRolesAndMemberCount() {
        when(keycloakSyncService.getGroup(GROUP_ID))
                .thenReturn(groupWithRoles("Dhaka Branch Managers", CLIENT_UUID, "BRANCH_MANAGER"));
        when(keycloakSyncService.listGroupMembers(eq(GROUP_ID), eq(0), anyInt()))
                .thenReturn(List.of(user("ahmed"), user("karim")));

        GroupResponse response = groupService.getGroup(GROUP_ID);

        assertThat(response.getName()).isEqualTo("Dhaka Branch Managers");
        assertThat(response.getAssignedRoles()).hasSize(1);
        assertThat(response.getAssignedRoles().get(0).getName()).isEqualTo("BRANCH_MANAGER");
        assertThat(response.getMemberCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException for unknown group id")
    void shouldThrowForUnknownGroup() {
        when(keycloakSyncService.getGroup("unknown-id"))
                .thenThrow(new ResourceNotFoundException("Group not found with id: unknown-id"));

        assertThatThrownBy(() -> groupService.getGroup("unknown-id"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("unknown-id");
    }

    // ---------------------------------------------------------------
    // deleteGroup
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should delete group successfully")
    void shouldDeleteGroup() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        doNothing().when(keycloakSyncService).deleteGroup(GROUP_ID);

        groupService.deleteGroup(GROUP_ID);

        verify(keycloakSyncService).deleteGroup(GROUP_ID);
    }

    @Test
    @DisplayName("should not delete if group does not exist")
    void shouldNotDeleteUnknownGroup() {
        when(keycloakSyncService.getGroup(GROUP_ID))
                .thenThrow(new ResourceNotFoundException("Group not found with id: " + GROUP_ID));

        assertThatThrownBy(() -> groupService.deleteGroup(GROUP_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(keycloakSyncService, never()).deleteGroup(any());
    }

    // ---------------------------------------------------------------
    // assignRoleBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should assign role bundle to group and return updated group")
    void shouldAssignRoleBundle() {
        when(keycloakSyncService.getGroup(GROUP_ID))
                .thenReturn(groupWithRoles("Dhaka Branch Managers", CLIENT_UUID, "BRANCH_MANAGER"));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "BRANCH_MANAGER"))
                .thenReturn(bundle("BRANCH_MANAGER"));
        doNothing().when(keycloakSyncService)
                .addGroupClientRoles(eq(GROUP_ID), eq(CLIENT_UUID), any());
        when(keycloakSyncService.listGroupMembers(eq(GROUP_ID), eq(0), anyInt()))
                .thenReturn(List.of());

        GroupResponse response = groupService.assignRoleBundle(
                GROUP_ID, assignRequest(CLIENT_UUID, "BRANCH_MANAGER"));

        assertThat(response.getAssignedRoles()).hasSize(1);
        verify(keycloakSyncService).addGroupClientRoles(eq(GROUP_ID), eq(CLIENT_UUID), any());
    }

    // ---------------------------------------------------------------
    // removeRoleBundle
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should remove role bundle from group")
    void shouldRemoveRoleBundle() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "BRANCH_MANAGER"))
                .thenReturn(bundle("BRANCH_MANAGER"));
        when(keycloakSyncService.listGroupClientRoles(GROUP_ID, CLIENT_UUID))
                .thenReturn(List.of(bundle("BRANCH_MANAGER")));
        doNothing().when(keycloakSyncService)
                .removeGroupClientRole(eq(GROUP_ID), eq(CLIENT_UUID), any());

        groupService.removeRoleBundle(GROUP_ID, CLIENT_UUID, "BRANCH_MANAGER");

        verify(keycloakSyncService).removeGroupClientRole(eq(GROUP_ID), eq(CLIENT_UUID), any());
    }

    @Test
    @DisplayName("should throw when removing a role bundle not assigned to the group")
    void shouldThrowWhenRemovingUnassignedBundle() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        when(keycloakSyncService.getClientRole(CLIENT_UUID, "BRANCH_MANAGER"))
                .thenReturn(bundle("BRANCH_MANAGER"));
        when(keycloakSyncService.listGroupClientRoles(GROUP_ID, CLIENT_UUID))
                .thenReturn(List.of()); // not assigned

        assertThatThrownBy(() ->
                groupService.removeRoleBundle(GROUP_ID, CLIENT_UUID, "BRANCH_MANAGER"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("not assigned");

        verify(keycloakSyncService, never()).removeGroupClientRole(any(), any(), any());
    }

    // ---------------------------------------------------------------
    // Members
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should list group members with pagination")
    void shouldListMembers() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        when(keycloakSyncService.listGroupMembers(GROUP_ID, 0, 20))
                .thenReturn(List.of(user("ahmed"), user("karim")));

        PagedResponse<GroupMemberResponse> result = groupService.listMembers(GROUP_ID, 0, 20);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent())
                .extracting(GroupMemberResponse::getUsername)
                .containsExactly("ahmed", "karim");
    }

    @Test
    @DisplayName("should add user to group")
    void shouldAddMember() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        doNothing().when(keycloakSyncService).addUserToGroup("user-uuid-ahmed", GROUP_ID);

        groupService.addMember(GROUP_ID, memberRequest("user-uuid-ahmed"));

        verify(keycloakSyncService).addUserToGroup("user-uuid-ahmed", GROUP_ID);
    }

    @Test
    @DisplayName("should remove user from group")
    void shouldRemoveMember() {
        when(keycloakSyncService.getGroup(GROUP_ID)).thenReturn(group("Dhaka Branch Managers"));
        doNothing().when(keycloakSyncService).removeUserFromGroup("user-uuid-ahmed", GROUP_ID);

        groupService.removeMember(GROUP_ID, "user-uuid-ahmed");

        verify(keycloakSyncService).removeUserFromGroup("user-uuid-ahmed", GROUP_ID);
    }
}
