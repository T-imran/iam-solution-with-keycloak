package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.AuthAuditLogResponse;
import com.era.ums.modules.auth.service.AuthAuditLogService;
import com.era.ums.modules.auth.swagger.AuthAuditLogControllerDocs;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/audit")
public class AuthAuditLogController implements AuthAuditLogControllerDocs {

    private final AuthAuditLogService authAuditLogService;

    public AuthAuditLogController(AuthAuditLogService authAuditLogService) {
        this.authAuditLogService = authAuditLogService;
    }

    @GetMapping("/auth")
    public ResponseEntity<ApiResponse<PagedResponse<AuthAuditLogResponse>>> getAuthAuditLogs(
            @RequestParam(required = false) AuthEventType eventType,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PagedResponse<AuthAuditLogResponse> result =
                authAuditLogService.getAuditLogs(eventType, username, fromDate, toDate, page, size);

        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
