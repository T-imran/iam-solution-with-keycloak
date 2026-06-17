package com.era.ums.modules.auth.service;

import com.era.ums.shared.exception.KeycloakSyncException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TokenResourceAccessService")
class TokenResourceAccessServiceTest {

    // Uses a real ObjectMapper — no Spring context needed; Jackson is always on classpath
    private final TokenResourceAccessService service =
            new TokenResourceAccessService(new ObjectMapper());

    /**
     * Builds a fake JWT (header.payload.signature) from an arbitrary payload map.
     * The signature is a stub — TokenResourceAccessService only decodes the payload.
     */
    private String jwt(Map<String, Object> payload) throws Exception {
        String json = new ObjectMapper().writeValueAsString(payload);
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return "eyJhbGciOiJSUzI1NiJ9." + encoded + ".stub-signature";
    }

    // ---------------------------------------------------------------
    // hasClientAccess — success paths
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("hasClientAccess — granted")
    class HasClientAccessGranted {

        @Test
        @DisplayName("should return true when resource_access contains clientId with non-empty roles")
        void shouldReturnTrueForValidClientRoles() throws Exception {
            String token = jwt(Map.of(
                    "sub", "user-uuid",
                    "resource_access", Map.of(
                            "ums-admin", Map.of("roles", List.of("admin", "user"))
                    )
            ));

            assertThat(service.hasClientAccess(token, "ums-admin")).isTrue();
        }

        @Test
        @DisplayName("should return true when client has a single role")
        void shouldReturnTrueForSingleRole() throws Exception {
            String token = jwt(Map.of(
                    "resource_access", Map.of(
                            "my-client", Map.of("roles", List.of("viewer"))
                    )
            ));

            assertThat(service.hasClientAccess(token, "my-client")).isTrue();
        }
    }

    // ---------------------------------------------------------------
    // hasClientAccess — denied paths
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("hasClientAccess — denied")
    class HasClientAccessDenied {

        @Test
        @DisplayName("should return false when resource_access claim is absent")
        void shouldReturnFalseWhenResourceAccessAbsent() throws Exception {
            String token = jwt(Map.of("sub", "user-uuid"));

            assertThat(service.hasClientAccess(token, "ums-admin")).isFalse();
        }

        @Test
        @DisplayName("should return false when clientId is not present in resource_access")
        void shouldReturnFalseWhenClientNotInResourceAccess() throws Exception {
            String token = jwt(Map.of(
                    "resource_access", Map.of(
                            "other-client", Map.of("roles", List.of("admin"))
                    )
            ));

            assertThat(service.hasClientAccess(token, "ums-admin")).isFalse();
        }

        @Test
        @DisplayName("should return false when roles list is empty")
        void shouldReturnFalseWhenRolesEmpty() throws Exception {
            String token = jwt(Map.of(
                    "resource_access", Map.of(
                            "ums-admin", Map.of("roles", List.of())
                    )
            ));

            assertThat(service.hasClientAccess(token, "ums-admin")).isFalse();
        }

        @Test
        @DisplayName("should return false when client entry has no roles key")
        void shouldReturnFalseWhenRolesKeyAbsent() throws Exception {
            String token = jwt(Map.of(
                    "resource_access", Map.of(
                            "ums-admin", Map.of("other-key", "value")
                    )
            ));

            assertThat(service.hasClientAccess(token, "ums-admin")).isFalse();
        }
    }

    // ---------------------------------------------------------------
    // hasClientAccess — error paths
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("hasClientAccess — invalid token")
    class HasClientAccessInvalidToken {

        @Test
        @DisplayName("should throw KeycloakSyncException when token has only one part")
        void shouldThrowForSinglePartToken() {
            assertThatThrownBy(() -> service.hasClientAccess("only-one-part", "ums-admin"))
                    .isInstanceOf(KeycloakSyncException.class);
        }

        @Test
        @DisplayName("should throw KeycloakSyncException when payload is not valid Base64")
        void shouldThrowForInvalidBase64Payload() {
            assertThatThrownBy(() -> service.hasClientAccess("header.!!!invalid_base64!!!.sig", "ums-admin"))
                    .isInstanceOf(KeycloakSyncException.class);
        }

        @Test
        @DisplayName("should throw KeycloakSyncException when payload is not valid JSON")
        void shouldThrowForNonJsonPayload() {
            String notJson = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString("this is not json".getBytes(StandardCharsets.UTF_8));
            String token = "header." + notJson + ".sig";

            assertThatThrownBy(() -> service.hasClientAccess(token, "ums-admin"))
                    .isInstanceOf(KeycloakSyncException.class);
        }
    }
}
