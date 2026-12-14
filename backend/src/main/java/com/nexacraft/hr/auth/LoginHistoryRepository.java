package com.nexacraft.hr.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {
    List<LoginHistory> findTop50ByOrderByCreatedAtDesc();
    List<LoginHistory> findTop30ByUserIdOrderByCreatedAtDesc(Long userId);
}
