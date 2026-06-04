package com.era.ums.modules.credentialmanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ResetPasswordResponse {
    private String message;
    private boolean temporary;
}