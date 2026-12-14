package com.nexacraft.hr.audit;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.PageResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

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
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();

        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (et != null) {
                predicates.add(cb.equal(root.get("entityType"), et));
            }
            if (act != null) {
                predicates.add(cb.equal(root.get("action"), act));
            }
            if (q != null) {
                String pattern = "%" + q + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("summary")), pattern),
                        cb.like(cb.lower(root.get("actorEmail")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return ApiResponse.ok(PageResponse.from(
                auditLogRepository.findAll(
                        spec,
                        PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"))
                )
        ));
    }
}
