package com.era.ums.modules.users.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Schema(description = "Request body for creating a new user account")
@Getter
@Setter
public class CreateUserRequest {

    @Schema(description = "Unique login username for the user", example = "ahmed.khan")
    @NotBlank(message = "Username is required")
    @Size(max = 100, message = "Username must be at most 100 characters")
    private String username;

    @Schema(description = "User's email address — must be unique across all users", example = "ahmed.khan@era.com")
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must be at most 255 characters")
    private String email;

    @Schema(description = "User's first name", example = "Ahmed")
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must be at most 100 characters")
    private String firstName;

    @Schema(description = "User's last name", example = "Khan")
    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name must be at most 100 characters")
    private String lastName;

    @Schema(description = "User's mobile number — must be unique across all users", example = "01813484333")
    @Size(max = 30, message = "Mobile number must be at most 30 characters")
    private String mobileNumber;

    @Schema(hidden = true)
    private String password;
}
