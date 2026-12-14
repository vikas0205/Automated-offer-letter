package com.nexacraft.hr.audit;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.PageResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {
    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('AUDIT_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<AuditLog>> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        String et = (entityType == null || entityType.isBlank()) ? null : entityType.trim();
        String act = (action == null || action.isBlank()) ? null : action.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim();
        return ApiResponse.ok(PageResponse.from(
                auditLogRepository.search(et, act, q, PageRequest.of(page, Math.min(size, 100)))
        ));
    }
}
