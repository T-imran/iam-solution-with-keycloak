package com.era.ums.modules.users.web;

import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserStatusRequest;
import com.era.ums.modules.users.dto.UserResponse;
import com.era.ums.modules.users.service.UserService;
import com.era.ums.modules.users.swagger.UserControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController implements UserControllerDocs {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "User created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String email,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {

        PagedResponse<UserResponse> result =
                userService.listUsers(search, username, email, page, size);

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/suggest-password")
    public ResponseEntity<ApiResponse<String>> suggestPassword() {
        return ResponseEntity.ok(
                ApiResponse.success(userService.generateSuggestedPassword()));
    }

    @GetMapping("/{userID}")
    public ResponseEntity<ApiResponse<UserResponse>> getSingleUser(@PathVariable String userID) {
        UserResponse response = userService.getSingleUser(userID);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping("/{userID}")
    public ResponseEntity<ApiResponse<UserResponse>> patchUser(
            @PathVariable String userID,
            @Valid @RequestBody UpdateUserRequest request) {
        UserResponse response = userService.patchUser(userID, request);
        return ResponseEntity.ok(ApiResponse.success(response, "User updated successfully"));
    }

    @PatchMapping("/{userID}/status")
    public ResponseEntity<ApiResponse<String>> updateUserStatus(
            @PathVariable String userID,
            @Valid @RequestBody UpdateUserStatusRequest request) {

        userService.updateUserStatus(userID, request.getEnabled());

        String message = Boolean.TRUE.equals(request.getEnabled())
                ? "User enabled successfully"
                : "User disabled successfully";

        return ResponseEntity.ok(ApiResponse.success(null, message));
    }

//    @DeleteMapping("/{userID}")
//    public ResponseEntity<ApiResponse<String>> disableUser(@PathVariable String userID) {
//        userService.disableUser(userID);
//        return ResponseEntity.ok(ApiResponse.success("User disabled successfully"));
//    }
}
