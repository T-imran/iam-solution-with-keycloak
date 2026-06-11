package com.era.ums.modules.credential.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CredentialItemResponse {

    private String id;
    private String type;
    private String userLabel;
    private String createdAt;
    private CredentialDataResponse data;
}
