package com.nexacraft.hr.security;

import com.nexacraft.hr.user.Permission;
import com.nexacraft.hr.user.Role;
import com.nexacraft.hr.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class UserPrincipal implements UserDetails {
    private final Long id;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final boolean active;
    private final Instant lockedUntil;
    private final Long departmentId;
    private final String departmentCode;
    private final Set<String> roleCodes;
    private final Set<String> permissionCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.active = user.isActive() && user.getDeletedAt() == null;
        this.lockedUntil = user.getLockedUntil();
        this.departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        this.departmentCode = user.getDepartment() != null ? user.getDepartment().getCode() : null;
        this.roleCodes = user.getRoles().stream().map(Role::getCode).collect(Collectors.toUnmodifiableSet());
        this.permissionCodes = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getCode)
                .collect(Collectors.toUnmodifiableSet());

        List<GrantedAuthority> auths = new ArrayList<>();
        for (String role : roleCodes) {
            auths.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        for (String perm : permissionCodes) {
            auths.add(new SimpleGrantedAuthority(perm));
        }
        this.authorities = Collections.unmodifiableList(auths);
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentCode() { return departmentCode; }
    public Set<String> getRoleCodes() { return roleCodes; }
    public Set<String> getPermissionCodes() { return permissionCodes; }

    public boolean isGlobalAccess() {
        return roleCodes.contains("SUPER_ADMIN")
                || roleCodes.contains("HR_ADMIN")
                || roleCodes.contains("APPROVER")
                || roleCodes.contains("VIEWER")
                || roleCodes.contains("HR_STAFF");
    }

    public String getScopedDepartmentCode() {
        if (roleCodes.contains("SUPER_ADMIN") || roleCodes.contains("HR_ADMIN")) return null;
        if (departmentCode != null) return departmentCode;
        if (roleCodes.contains("TECHNICAL_HR")) return "TECHNICAL";
        if (roleCodes.contains("FREELANCE_HR_MANAGER")) return "FREELANCE_HR";
        if (roleCodes.contains("TELECALLER_HR")) return "TELECALLER";
        return null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override
    public String getPassword() { return passwordHash; }
    @Override
    public String getUsername() { return email; }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(Instant.now());
    }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return active; }
}
