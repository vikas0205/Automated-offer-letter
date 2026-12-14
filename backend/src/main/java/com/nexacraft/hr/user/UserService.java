package com.nexacraft.hr.user;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public record CreateUserRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            String phone,
            Long departmentId,
            @NotEmpty Set<String> roleCodes
    ) {}

    public record UpdateUserRequest(
            @NotBlank String fullName,
            String phone,
            Long departmentId,
            @NotEmpty Set<String> roleCodes,
            Boolean active
    ) {}

    public record UserDto(
            Long id,
            String fullName,
            String email,
            String phone,
            boolean active,
            Long departmentId,
            String departmentName,
            String departmentCode,
            Set<String> roleCodes,
            Instant lastLoginAt,
            Instant createdAt
    ) {
        public static UserDto from(User u) {
            return new UserDto(
                    u.getId(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getPhone(),
                    u.isActive(),
                    u.getDepartment() != null ? u.getDepartment().getId() : null,
                    u.getDepartment() != null ? u.getDepartment().getName() : null,
                    u.getDepartment() != null ? u.getDepartment().getCode() : null,
                    u.getRoles().stream().map(Role::getCode).collect(Collectors.toSet()),
                    u.getLastLoginAt(),
                    u.getCreatedAt()
            );
        }
    }

    public List<UserDto> listUsers() {
        return userRepository.findByDeletedAtIsNullOrderByCreatedAtDesc().stream()
                .map(UserDto::from)
                .toList();
    }

    public List<Role> listRoles() {
        return roleRepository.findAll();
    }

    @Transactional
    public UserDto createUser(CreateUserRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)) {
            throw new Exceptions.DuplicateResourceException("A user with this email already exists: " + normalizedEmail);
        }
        Set<Role> roles = resolveRoles(req.roleCodes());
        Department dept = req.departmentId() != null
                ? departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"))
                : null;

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone());
        user.setDepartment(dept);
        user.setRoles(roles);
        user.setActive(true);
        user = userRepository.save(user);

        auditService.log("USER_CREATED", "USER", user.getId(), "Created user " + user.getEmail(), Map.of("roles", req.roleCodes()));
        return UserDto.from(user);
    }

    @Transactional
    public UserDto updateUser(Long id, UpdateUserRequest req) {
        User user = userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("User not found"));

        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        if (req.departmentId() != null) {
            user.setDepartment(departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found")));
        } else {
            user.setDepartment(null);
        }
        user.setRoles(resolveRoles(req.roleCodes()));
        if (req.active() != null) {
            user.setActive(req.active());
        }
        user = userRepository.save(user);

        auditService.log("USER_UPDATED", "USER", user.getId(), "Updated user " + user.getEmail(), Map.of("roles", req.roleCodes(), "active", user.isActive()));
        return UserDto.from(user);
    }

    @Transactional
    public UserDto toggleActive(Long id, boolean active) {
        User user = userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("User not found"));
        user.setActive(active);
        if (active) {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
        }
        user = userRepository.save(user);
        auditService.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER", user.getId(),
                (active ? "Activated" : "Deactivated") + " user " + user.getEmail(), null);
        return UserDto.from(user);
    }

    @Transactional
    public void adminResetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new Exceptions.BadRequestException("Password must be at least 8 characters");
        }
        User user = userRepository.findById(id)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        auditService.log("USER_PASSWORD_RESET", "USER", user.getId(), "Admin reset password for " + user.getEmail(), null);
    }

    private Set<Role> resolveRoles(Set<String> codes) {
        Set<Role> roles = roleRepository.findByCodeIn(codes);
        if (roles.size() != codes.size()) {
            throw new Exceptions.BadRequestException("One or more invalid role codes provided");
        }
        return roles;
    }
}
