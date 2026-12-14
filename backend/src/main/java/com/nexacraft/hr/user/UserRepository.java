package com.nexacraft.hr.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);
    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);
    List<User> findByDeletedAtIsNullOrderByCreatedAtDesc();
    List<User> findByRolesCodeAndActiveTrueAndDeletedAtIsNull(String roleCode);
}
