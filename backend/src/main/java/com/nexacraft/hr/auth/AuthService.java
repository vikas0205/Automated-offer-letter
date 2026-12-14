package com.nexacraft.hr.auth;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.security.JwtService;
import com.nexacraft.hr.security.UserPrincipal;
import com.nexacraft.hr.user.Role;
import com.nexacraft.hr.user.User;
import com.nexacraft.hr.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final UserSessionRepository sessionRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final int maxFailedAttempts;
    private final int lockoutMinutes;
    private final int resetExpMinutes;

    public AuthService(
            UserRepository userRepository,
            UserSessionRepository sessionRepository,
            LoginHistoryRepository loginHistoryRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            @Value("${app.auth.max-failed-attempts:5}") int maxFailedAttempts,
            @Value("${app.auth.lockout-minutes:15}") int lockoutMinutes,
            @Value("${app.auth.password-reset-expiration-minutes:30}") int resetExpMinutes
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.loginHistoryRepository = loginHistoryRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutMinutes = lockoutMinutes;
        this.resetExpMinutes = resetExpMinutes;
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record RefreshRequest(@NotBlank String refreshToken) {}
    public record ForgotPasswordRequest(@NotBlank @Email String email) {}
    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 8) String newPassword) {}

    public record AuthUserDto(
            Long id,
            String fullName,
            String email,
            String phone,
            boolean active,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String scopedDepartmentCode,
            Set<String> roles,
            Set<String> permissions,
            Instant lastLoginAt
    ) {
        public static AuthUserDto from(User user, UserPrincipal principal) {
            return new AuthUserDto(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone(),
                    user.isActive(),
                    user.getDepartment() != null ? user.getDepartment().getId() : null,
                    user.getDepartment() != null ? user.getDepartment().getCode() : null,
                    user.getDepartment() != null ? user.getDepartment().getName() : null,
                    principal.getScopedDepartmentCode(),
                    principal.getRoleCodes(),
                    principal.getPermissionCodes(),
                    user.getLastLoginAt()
            );
        }
    }

    public record LoginResponse(
            String accessToken,
            String refreshToken,
            long expiresInMs,
            AuthUserDto user
    ) {}

    @Transactional
    public LoginResponse login(LoginRequest req, HttpServletRequest httpReq) {
        String email = req.email().trim().toLowerCase();
        String ip = extractIp(httpReq);
        String ua = httpReq != null ? truncate(httpReq.getHeader("User-Agent"), 480) : null;

        Optional<User> userOpt = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email);
        if (userOpt.isEmpty()) {
            recordLoginHistory(null, email, false, ip, ua, "Unknown email");
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userOpt.get();
        if (!user.isActive()) {
            recordLoginHistory(user.getId(), email, false, ip, ua, "Account deactivated");
            throw new BadCredentialsException("Account is deactivated. Contact administrator.");
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            recordLoginHistory(user.getId(), email, false, ip, ua, "Account locked");
            throw new LockedException("Account is temporarily locked due to multiple failed login attempts");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(Instant.now().plus(lockoutMinutes, ChronoUnit.MINUTES));
            }
            userRepository.save(user);
            recordLoginHistory(user.getId(), email, false, ip, ua, "Invalid password");
            throw new BadCredentialsException("Invalid email or password");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefresh = generateSecureToken();

        UserSession session = new UserSession();
        session.setUser(user);
        session.setRefreshTokenHash(sha256(rawRefresh));
        session.setIpAddress(ip);
        session.setUserAgent(ua);
        session.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        sessionRepository.save(session);

        recordLoginHistory(user.getId(), email, true, ip, ua, null);
        auditService.log("USER_LOGIN", "USER", user.getId(), "User logged in: " + user.getEmail(), Map.of("ip", ip != null ? ip : ""));

        return new LoginResponse(accessToken, rawRefresh, jwtService.getAccessExpirationMs(), AuthUserDto.from(user, principal));
    }

    @Transactional
    public LoginResponse refresh(RefreshRequest req, HttpServletRequest httpReq) {
        String hash = sha256(req.refreshToken());
        UserSession session = sessionRepository.findByRefreshTokenHashAndRevokedAtIsNull(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired refresh token"));

        if (session.getExpiresAt().isBefore(Instant.now())) {
            session.setRevokedAt(Instant.now());
            sessionRepository.save(session);
            throw new BadCredentialsException("Refresh token expired");
        }

        User user = session.getUser();
        if (!user.isActive() || user.getDeletedAt() != null) {
            throw new BadCredentialsException("User account is inactive");
        }

        // Rotate refresh token
        session.setRevokedAt(Instant.now());
        sessionRepository.save(session);

        String newRawRefresh = generateSecureToken();
        UserSession nextSession = new UserSession();
        nextSession.setUser(user);
        nextSession.setRefreshTokenHash(sha256(newRawRefresh));
        nextSession.setIpAddress(extractIp(httpReq));
        nextSession.setUserAgent(httpReq != null ? truncate(httpReq.getHeader("User-Agent"), 480) : null);
        nextSession.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        sessionRepository.save(nextSession);

        UserPrincipal principal = new UserPrincipal(user);
        String newAccess = jwtService.generateAccessToken(principal);
        return new LoginResponse(newAccess, newRawRefresh, jwtService.getAccessExpirationMs(), AuthUserDto.from(user, principal));
    }

    @Transactional
    public void logout(String refreshToken, UserPrincipal principal) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            sessionRepository.findByRefreshTokenHashAndRevokedAtIsNull(sha256(refreshToken))
                    .ifPresent(s -> {
                        s.setRevokedAt(Instant.now());
                        sessionRepository.save(s);
                    });
        }
        if (principal != null) {
            auditService.log("USER_LOGOUT", "USER", principal.getId(), "User logged out: " + principal.getEmail(), null);
        }
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest req) {
        userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(req.email().trim()).ifPresent(user -> {
            String rawToken = generateSecureToken();
            PasswordResetToken prt = new PasswordResetToken();
            prt.setUser(user);
            prt.setTokenHash(sha256(rawToken));
            prt.setExpiresAt(Instant.now().plus(resetExpMinutes, ChronoUnit.MINUTES));
            resetTokenRepository.save(prt);
            log.info("Password reset requested for user {} (token generated, valid {} mins)", user.getEmail(), resetExpMinutes);
            auditService.log("PASSWORD_RESET_REQUESTED", "USER", user.getId(), "Password reset requested for " + user.getEmail(), null);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        PasswordResetToken prt = resetTokenRepository.findByTokenHashAndUsedAtIsNull(sha256(req.token()))
                .orElseThrow(() -> new Exceptions.BadRequestException("Invalid or already used password reset token"));
        if (prt.getExpiresAt().isBefore(Instant.now())) {
            throw new Exceptions.BadRequestException("Password reset token has expired");
        }
        User user = prt.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        prt.setUsedAt(Instant.now());
        resetTokenRepository.save(prt);

        for (UserSession s : sessionRepository.findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(user.getId())) {
            s.setRevokedAt(Instant.now());
            sessionRepository.save(s);
        }
        auditService.log("PASSWORD_RESET_COMPLETED", "USER", user.getId(), "Password reset completed for " + user.getEmail(), null);
    }

    public AuthUserDto getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("User not found"));
        return AuthUserDto.from(user, new UserPrincipal(user));
    }

    public List<UserSession> getActiveSessions(Long userId) {
        return sessionRepository.findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void revokeSession(Long sessionId, Long userId) {
        UserSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Session not found"));
        if (!session.getUser().getId().equals(userId)) {
            throw new Exceptions.ForbiddenOperationException("Cannot revoke another user's session");
        }
        session.setRevokedAt(Instant.now());
        sessionRepository.save(session);
    }

    public List<LoginHistory> getLoginHistory(UserPrincipal principal) {
        if (principal.getRoleCodes().contains("SUPER_ADMIN")) {
            return loginHistoryRepository.findTop50ByOrderByCreatedAtDesc();
        }
        return loginHistoryRepository.findTop30ByUserIdOrderByCreatedAtDesc(principal.getId());
    }

    private void recordLoginHistory(Long userId, String email, boolean success, String ip, String ua, String reason) {
        LoginHistory lh = new LoginHistory();
        lh.setUserId(userId);
        lh.setEmailAttempted(email);
        lh.setSuccess(success);
        lh.setIpAddress(ip);
        lh.setUserAgent(ua);
        lh.setFailureReason(reason);
        loginHistoryRepository.save(lh);
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String extractIp(HttpServletRequest req) {
        if (req == null) return null;
        String fwd = req.getHeader("X-Forwarded-For");
        return (fwd != null && !fwd.isBlank()) ? fwd.split(",")[0].trim() : req.getRemoteAddr();
    }

    private String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
