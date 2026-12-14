package com.nexacraft.hr.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    public void log(String action, String entityType, Object entityId, String summary, Object details) {
        AuditLog entry = new AuditLog();
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId != null ? String.valueOf(entityId) : null);
        entry.setSummary(summary);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            entry.setActorId(principal.getId());
            entry.setActorEmail(principal.getEmail());
            entry.setActorRole(String.join(",", principal.getRoleCodes()));
        } else {
            entry.setActorEmail("system");
            entry.setActorRole("SYSTEM");
        }

        if (details != null) {
            try {
                entry.setDetailsJson(details instanceof String s ? s : objectMapper.writeValueAsString(details));
            } catch (Exception ignored) {
                entry.setDetailsJson(String.valueOf(details));
            }
        }

        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String forwarded = req.getHeader("X-Forwarded-For");
            entry.setIpAddress(forwarded != null ? forwarded.split(",")[0].trim() : req.getRemoteAddr());
        }

        auditLogRepository.save(entry);
    }
}
