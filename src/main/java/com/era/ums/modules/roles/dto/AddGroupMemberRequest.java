package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class AddGroupMemberRequest {

    @NotBlank(message = "user ID is required")
    private String userID;
}