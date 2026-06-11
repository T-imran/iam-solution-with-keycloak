package com.era.ums.modules.credential.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

@Getter
@Builder
public class CredentialDataResponse {

    private String algorithm;
    private Integer hashIterations;
    private Map<String, Object> additionalParameters;
}
