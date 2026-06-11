package com.era.ums.modules.users.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Schema(description = "Request body for partially updating a user profile. Only include fields you want to change — omitted fields are left unchanged.")
@Getter
@Setter
public class UpdateUserRequest {

    @Schema(description = "New username — must be unique across all users", example = "ahmed.khan.updated")
    @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
    private String username;

    @Schema(description = "New email address — must be unique across all users", example = "ahmed.updated@era.com")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must be at most 255 characters")
    private String email;

    @Schema(description = "User's first name", example = "Ahmed")
    @Size(max = 100, message = "First name must be at most 100 characters")
    private String firstName;

    @Schema(description = "User's last name", example = "Khan")
    @Size(max = 100, message = "Last name must be at most 100 characters")
    private String lastName;

    @Schema(description = "User's mobile number — must be unique across all users", example = "01813484333")
    @Size(max = 30, message = "Mobile number must be at most 30 characters")
    private String mobileNumber;

    @Schema(description = "Set to true to activate the account, false to deactivate", example = "true")
    private Boolean isActive;
}
