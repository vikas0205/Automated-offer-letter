package com.nexacraft.hr.config;

import com.nexacraft.hr.user.Role;
import com.nexacraft.hr.user.RoleRepository;
import com.nexacraft.hr.user.User;
import com.nexacraft.hr.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class BootstrapAdminRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;

    public BootstrapAdminRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.bootstrap-admin-email:admin@nexacraft.com}") String adminEmail,
            @Value("${app.auth.bootstrap-admin-password:Admin@12345}") String adminPassword,
            @Value("${app.auth.bootstrap-admin-name:NexaCraft Super Admin}") String adminName
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminName = adminName;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            Role superAdminRole = roleRepository.findByCode("SUPER_ADMIN")
                    .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role not seeded"));
            User admin = new User();
            admin.setFullName(adminName);
            admin.setEmail(adminEmail.toLowerCase());
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setActive(true);
            admin.setRoles(Set.of(superAdminRole));
            userRepository.save(admin);
            log.info("Bootstrapped initial SUPER_ADMIN account: {}", adminEmail);
        }
    }
}
