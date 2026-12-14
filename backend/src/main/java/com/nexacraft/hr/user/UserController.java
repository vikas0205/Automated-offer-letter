package com.nexacraft.hr.user;

import com.nexacraft.hr.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<List<UserService.UserDto>> listUsers() {
        return ApiResponse.ok(userService.listUsers());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN') or hasAuthority('OFFER_VIEW')")
    public ApiResponse<List<Role>> listRoles() {
        return ApiResponse.ok(userService.listRoles());
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<UserService.UserDto> createUser(@Valid @RequestBody UserService.CreateUserRequest req) {
        return ApiResponse.ok("User created", userService.createUser(req));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<UserService.UserDto> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserService.UpdateUserRequest req
    ) {
        return ApiResponse.ok("User updated", userService.updateUser(id, req));
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<UserService.UserDto> toggleStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ApiResponse.ok("User status updated", userService.toggleActive(id, active));
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAuthority('USER_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        userService.adminResetPassword(id, body.get("newPassword"));
        return ApiResponse.ok("Password reset successfully", null);
    }
}
