package com.nexacraft.hr.auth;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthService.LoginResponse> login(
            @Valid @RequestBody AuthService.LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok("Login successful", authService.login(request, httpRequest));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthService.LoginResponse> refresh(
            @Valid @RequestBody AuthService.RefreshRequest request,
            HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok("Token refreshed", authService.refresh(request, httpRequest));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String refreshToken = body != null ? body.get("refreshToken") : null;
        authService.logout(refreshToken, principal);
        return ApiResponse.ok("Logged out successfully", null);
    }

    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody AuthService.ForgotPasswordRequest request) {
        authService.requestPasswordReset(request);
        return ApiResponse.ok("If the account exists, password reset instructions have been issued.", null);
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody AuthService.ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok("Password has been reset successfully.", null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthService.AuthUserDto> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(authService.getCurrentUser(principal));
    }

    @GetMapping("/sessions")
    public ApiResponse<List<Map<String, Object>>> sessions(@AuthenticationPrincipal UserPrincipal principal) {
        List<Map<String, Object>> result = authService.getActiveSessions(principal.getId()).stream()
                .map(s -> Map.<String, Object>of(
                        "id", s.getId(),
                        "ipAddress", s.getIpAddress() != null ? s.getIpAddress() : "",
                        "userAgent", s.getUserAgent() != null ? s.getUserAgent() : "",
                        "expiresAt", s.getExpiresAt(),
                        "createdAt", s.getCreatedAt()
                )).toList();
        return ApiResponse.ok(result);
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> revokeSession(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        authService.revokeSession(id, principal.getId());
        return ApiResponse.ok("Session revoked", null);
    }

    @GetMapping("/login-history")
    public ApiResponse<List<LoginHistory>> loginHistory(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(authService.getLoginHistory(principal));
    }
}
