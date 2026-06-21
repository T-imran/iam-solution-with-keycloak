package com.era.ums.modules.clients.web;

import com.era.ums.modules.clients.dto.ClientCreateRequest;
import com.era.ums.modules.clients.dto.ClientResponse;
import com.era.ums.modules.clients.dto.ClientUpdateEnabledRequest;
import com.era.ums.modules.clients.service.ClientService;
import com.era.ums.modules.clients.swagger.ClientControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController implements ClientControllerDocs {


    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }


    @PostMapping
    public ResponseEntity<ApiResponse<ClientResponse>> register(@Valid @RequestBody ClientCreateRequest request) {
        ClientResponse response = clientService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response, "Client registered successfully"));
    }


    // -------------------------------------------------------------------------
    // GET /api/clients?page=0&size=10
    // -------------------------------------------------------------------------

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ClientResponse>>> list(
            @RequestParam(required = false) String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                ApiResponse.success(clientService.list(clientId, page, size))
        );
    }


    // -------------------------------------------------------------------------
    // GET /api/clients/{clientUuid}
    // -------------------------------------------------------------------------

    @GetMapping("/{clientUuid}")
    public ResponseEntity<ApiResponse<ClientResponse>> getById(@PathVariable String clientUuid) {
        return ResponseEntity.ok(
                ApiResponse.success(clientService.getById(clientUuid))
        );
    }


    // -------------------------------------------------------------------------
    // DELETE /api/clients/{clientUuid}
    // -------------------------------------------------------------------------

    @DeleteMapping("/{clientUuid}")
    public ResponseEntity<ApiResponse<String>> delete(@PathVariable String clientUuid) {
        clientService.delete(clientUuid);
        return ResponseEntity.ok(ApiResponse.success("Client deleted successfully"));
    }

    // -------------------------------------------------------------------------
    // PATCH /api/clients/{clientUuid}/enabled
    // -------------------------------------------------------------------------

    @PatchMapping("/{clientUuid}/enabled")
    public ResponseEntity<ApiResponse<ClientResponse>> updateEnabled(
            @PathVariable String clientUuid,
            @Valid @RequestBody ClientUpdateEnabledRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(clientService.updateEnabled(clientUuid, request), "Client enabled status updated successfully")
        );
    }
}
