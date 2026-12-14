package com.nexacraft.hr.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @Query("""
        SELECT n FROM Notification n
        WHERE n.userId = :userId OR (n.userId IS NULL AND (n.targetRole IS NULL OR n.targetRole IN :roles))
        ORDER BY n.createdAt DESC
    """)
    List<Notification> findForUser(@Param("userId") Long userId, @Param("roles") Collection<String> roles);

    @Query("""
        SELECT COUNT(n) FROM Notification n
        WHERE n.read = false AND (n.userId = :userId OR (n.userId IS NULL AND (n.targetRole IS NULL OR n.targetRole IN :roles)))
    """)
    long countUnreadForUser(@Param("userId") Long userId, @Param("roles") Collection<String> roles);
}
