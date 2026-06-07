package com.era.ums.modules.credential.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Data
public class ResetPasswordResponse {
    private String message;
    private boolean temporary;
}