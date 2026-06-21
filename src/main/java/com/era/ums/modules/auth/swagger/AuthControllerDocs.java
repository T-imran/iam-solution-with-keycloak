package com.era.ums.modules.auth.swagger;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.ResendOtpRequest;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Authentication", description = "Public and protected endpoints for login, token management, password reset, and the forgot-password OTP flow. All token operations are backed by Keycloak.")
public interface AuthControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/auth/login
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Login",
            description = """
                    Authenticates the user against Keycloak and returns an access token and refresh token.

                    **Login outcomes:**
                    - **Normal login** — returns `requiresPasswordReset: false` with a full token set.
                    - **Temporary password** — if the user was created by an admin and has not yet changed their password,
                      returns `requiresPasswordReset: true` with no token. The frontend must redirect to the reset-password screen.

                    **Notes:**
                    - `clientId` must match a configured Keycloak client (e.g. `ums-admin`).
                    - Repeated failed attempts will lock the account temporarily. See the brute force lockout error below.
                    - The `accessToken` is a short-lived JWT (typically 5–15 minutes). Use the refresh token to get a new one.
                    - `X-Device-ID` is optional. When provided, UMS tracks whether this device has logged in before.
                      If it is a new device, the user receives a notification. Generate a UUID on the client side and persist it
                      in local storage so the same value is sent on every login from that device.
                    """,
            parameters = {
                    @Parameter(
                            name = "X-Device-ID",
                            in = ParameterIn.HEADER,
                            required = false,
                            description = "Client-generated UUID that identifies the device. Persist in local storage and send on every login.",
                            schema = @Schema(type = "string", format = "uuid", example = "550e8400-e29b-41d4-a716-446655440000")
                    )
            }
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Login successful — token returned",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Success", value = """
                            {
                              "success": true,
                              "data": {
                                "requiresPasswordReset": false,
                                "username": "ahmed.khan",
                                "clientId": "ums-admin",
                                "token": {
                                  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5...",
                                  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5...",
                                  "tokenType": "Bearer",
                                  "expiresIn": 300,
                                  "refreshExpiresIn": 1800
                                }
                              },
                              "timestamp": "2026-06-09T10:00:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Login requires password reset — no token issued",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(name = "Requires Password Reset", value = """
                            {
                              "success": true,
                              "data": {
                                "requiresPasswordReset": true,
                                "username": "ahmed.khan",
                                "clientId": "ums-admin"
                              },
                              "timestamp": "2026-06-09T10:00:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid username or password"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Account disabled or temporarily locked due to too many failed attempts")
    })
    ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request);

    // -------------------------------------------------------------------------
    // API 2 — POST /api/v1/auth/reset-password
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Reset temporary password",
            description = """
                    Allows a user to change their temporary (admin-assigned) password to a permanent one.

                    **When to use:**
                    - Call this endpoint when the login response returns `requiresPasswordReset: true`.
                    - This is the first-login password change flow, not the forgot-password flow.

                    **Notes:**
                    - The `temporaryPassword` must be the exact password the admin set when creating the account.
                    - After a successful reset, the `UPDATE_PASSWORD` required action is cleared in Keycloak.
                    - The user can then log in normally with their new password.
                    - Users with a temporary password **cannot** use the forgot-password OTP flow.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Password reset successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Password reset successfully. Please login again with your new password.",
                              "data": "Password reset successfully",
                              "timestamp": "2026-06-09T10:05:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Temporary password is invalid, or the account does not have a temporary password set"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<ApiResponse<String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request);

    // -------------------------------------------------------------------------
    // API 3 — POST /api/v1/auth/forgot-password/request-otp
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Forgot password — request OTP",
            description = """
                    Sends a one-time password (OTP) to the user's registered email or mobile number to begin the forgot-password flow.

                    **Flow:**
                    1. Call this endpoint with the user's email or mobile number.
                    2. The user receives a 6-digit OTP.
                    3. Call `/verify-otp` with the OTP to get a `verificationToken`.
                    4. Call `/reset-password` with the `verificationToken` and new password.

                    **Notes:**
                    - This endpoint always returns `200` regardless of whether the user exists — this is intentional to prevent
                      account enumeration (an attacker cannot tell if an email is registered).
                    - OTP expires in **5 minutes** and allows a maximum of **5 attempts**.
                    - On `local` and `dev` profiles, the OTP is always `123456` (no email sent).
                    - Users with a temporary password (`forceChangePassword: true`) are **blocked** from this flow.
                      They must use the reset-password endpoint instead.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "OTP request accepted — if the user exists, an OTP has been sent",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "If the user exists, an OTP has been sent.",
                              "data": "OTP request accepted",
                              "timestamp": "2026-06-09T10:10:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "User has a temporary password and must use the reset-password flow instead")
    })
    ResponseEntity<ApiResponse<String>> requestForgotPasswordOtp(@Valid @RequestBody ForgotPasswordRequest request);

    // -------------------------------------------------------------------------
    // API 4 — POST /api/v1/auth/forgot-password/resend-otp
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Forgot password — resend OTP",
            description = """
                    Cancels the current active OTP and issues a new one to the same destination.

                    **When to use:**
                    - The user did not receive the original OTP (email/SMS delayed or lost).
                    - The original OTP expired (5-minute window) before the user entered it.

                    **Cooldown:**
                    - A new OTP can only be requested once every **60 seconds** per identifier.
                    - If called within the cooldown window, the endpoint returns `400` with the remaining wait time.

                    **Security behaviour:**
                    - Always returns `200` for unknown users — same as the request-otp endpoint (prevents account enumeration).
                    - Any previous active OTP for the same identifier is invalidated before the new one is issued.
                    - Users with a temporary password are blocked from this flow (same as request-otp).
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Resend accepted — if the user exists, a new OTP has been sent",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "If the user exists, a new OTP has been sent.",
                              "data": "OTP resend accepted",
                              "timestamp": "2026-06-16T10:12:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Cooldown active — too soon since the last OTP was sent",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": false,
                              "message": "Please wait 42 second(s) before requesting a new OTP.",
                              "timestamp": "2026-06-16T10:12:00.000Z"
                            }
                            """))
            )
    })
    ResponseEntity<ApiResponse<String>> resendForgotPasswordOtp(@Valid @RequestBody ResendOtpRequest request);

    // -------------------------------------------------------------------------
    // API 5 — POST /api/v1/auth/forgot-password/verify-otp
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Forgot password — verify OTP",
            description = """
                    Validates the OTP sent to the user and returns a `verificationToken` required for the final password reset step.

                    **Notes:**
                    - The `verificationToken` is valid for **10 minutes** after OTP verification.
                    - Maximum **5 wrong attempts** are allowed. After that the OTP is invalidated and a new one must be requested.
                    - The `identifier` and `requestMethod` must match exactly what was used in the request-otp step.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "OTP verified — verificationToken returned",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "OTP verified successfully",
                              "data": {
                                "verificationToken": "a3f7c812-1b4e-4d9a-bb23-7f5e2c9d0a11"
                              },
                              "timestamp": "2026-06-09T10:15:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid OTP, OTP expired, OTP already used, or attempt limit exceeded"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No active OTP request found for this identifier")
    })
    ResponseEntity<ApiResponse<VerifyForgotPasswordOtpResponse>> verifyForgotPasswordOtp(@Valid @RequestBody VerifyForgotPasswordOtpRequest request);

    // -------------------------------------------------------------------------
    // API 5 — POST /api/v1/auth/forgot-password/reset-password
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Forgot password — reset password",
            description = """
                    Resets the user's password using the `verificationToken` obtained from the verify-OTP step.

                    **Notes:**
                    - The `verificationToken` must be used within **10 minutes** of OTP verification.
                    - Each `verificationToken` can only be used once.
                    - After a successful reset, the user can log in with the new password immediately.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Password reset successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "message": "Password reset successfully. Please login with your new password.",
                              "data": "Password reset successfully",
                              "timestamp": "2026-06-09T10:20:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Verification token expired (10-minute window passed) or already used"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Verification token not found or OTP session not verified")
    })
    ResponseEntity<ApiResponse<String>> resetForgotPassword(@Valid @RequestBody ForgotPasswordResetRequest request);

    // -------------------------------------------------------------------------
    // API 6 — POST /api/v1/auth/refresh
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Refresh access token",
            description = """
                    Issues a new access token using a valid refresh token. Use this to extend the session
                    without asking the user to log in again.

                    **Notes:**
                    - The refresh token is rotated on each use — store the new `refreshToken` returned in the response.
                    - If the refresh token is expired or has been revoked (e.g. via logout), this returns `401`.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "New access token issued",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "accessToken": "eyJhbGciOiJSUzI1NiIsInR5...",
                                "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5...",
                                "tokenType": "Bearer",
                                "expiresIn": 300,
                                "refreshExpiresIn": 1800
                              },
                              "timestamp": "2026-06-09T10:25:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Refresh token expired or revoked — user must log in again")
    })
    ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request);

    // -------------------------------------------------------------------------
    // API 7 — POST /api/v1/auth/logout
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Logout",
            description = """
                    Revokes the refresh token in Keycloak, preventing it from being used to issue new access tokens.

                    **Notes:**
                    - Only the **refresh token** is invalidated. The **access token** remains valid until it naturally expires
                      (typically 5–15 minutes). The frontend should discard the access token immediately after logout.
                    - To fully terminate all active sessions for a user, use the Sessions API to revoke sessions by user ID.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Logged out successfully",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": "Logged out successfully",
                              "timestamp": "2026-06-09T10:30:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Refresh token is invalid or already revoked")
    })
    ResponseEntity<ApiResponse<String>> logout(@Valid @RequestBody LogoutRequest request);

    // -------------------------------------------------------------------------
    // API 8 — GET /api/v1/auth/me
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get current user",
            description = """
                    Returns the profile of the currently authenticated user based on the JWT in the `Authorization` header.

                    **Notes:**
                    - No request body needed — the user identity is read from the JWT `sub` claim.
                    - Returns `401` if the token is missing, expired, or invalid.
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Current user profile returned",
                    content = @Content(mediaType = "application/json", examples = @ExampleObject(value = """
                            {
                              "success": true,
                              "data": {
                                "id": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                "username": "ahmed.khan",
                                "email": "ahmed.khan@era.com",
                                "firstName": "Ahmed",
                                "lastName": "Khan",
                                "isActive": true,
                                "createdAt": "2026-06-08T22:03:27.467Z"
                              },
                              "timestamp": "2026-06-09T10:35:00.000Z"
                            }
                            """))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token")
    })
    ResponseEntity<ApiResponse<CurrentUserResponse>> getCurrentUser(Jwt jwt);
}
