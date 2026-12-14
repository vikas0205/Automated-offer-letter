package com.nexacraft.hr.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query("""
        SELECT a FROM AuditLog a
        WHERE (:entityType IS NULL OR a.entityType = :entityType)
          AND (:action IS NULL OR a.action = :action)
          AND (:search IS NULL OR LOWER(a.summary) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(a.actorEmail) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY a.createdAt DESC
    """)
    Page<AuditLog> search(
            @Param("entityType") String entityType,
            @Param("action") String action,
            @Param("search") String search,
            Pageable pageable
    );

    List<AuditLog> findTop10ByOrderByCreatedAtDesc();
}
