package com.nexacraft.hr.employee;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.company.DocumentSequenceService;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.offer.OfferLetter;
import com.nexacraft.hr.offer.OfferLetterRepository;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class EmployeeService {
    public static final Set<String> VALID_STATUSES = Set.of(
            "ACTIVE", "INACTIVE", "ON_NOTICE", "RESIGNED", "TERMINATED", "CONTRACT_COMPLETED"
    );

    private final EmployeeRepository employeeRepository;
    private final OfferLetterRepository offerRepository;
    private final DepartmentRepository departmentRepository;
    private final DocumentSequenceService sequenceService;
    private final AuditService auditService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            OfferLetterRepository offerRepository,
            DepartmentRepository departmentRepository,
            DocumentSequenceService sequenceService,
            AuditService auditService
    ) {
        this.employeeRepository = employeeRepository;
        this.offerRepository = offerRepository;
        this.departmentRepository = departmentRepository;
        this.sequenceService = sequenceService;
        this.auditService = auditService;
    }

    public record EmployeeDto(
            Long id,
            String employeeCode,
            Long candidateId,
            String candidateCode,
            Long offerLetterId,
            String offerNumber,
            String fullName,
            String email,
            String phone,
            String address,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String effectiveDesignation,
            String employmentType,
            LocalDate joiningDate,
            String workMode,
            String workLocation,
            String reportingManager,
            String compensationSnapshotJson,
            String employmentStatus,
            String offerLetterPath,
            String notes,
            Instant createdAt
    ) {
        public static EmployeeDto from(Employee e) {
            return new EmployeeDto(
                    e.getId(), e.getEmployeeCode(),
                    e.getCandidate().getId(), e.getCandidate().getCandidateCode(),
                    e.getOfferLetter().getId(), e.getOfferLetter().getOfferNumber(),
                    e.getFullName(), e.getEmail(), e.getPhone(), e.getAddress(),
                    e.getDepartment().getId(), e.getDepartment().getCode(), e.getDepartment().getName(),
                    e.getEffectiveDesignation(), e.getEmploymentType(), e.getJoiningDate(),
                    e.getWorkMode(), e.getWorkLocation(), e.getReportingManager(),
                    e.getCompensationSnapshotJson(), e.getEmploymentStatus(),
                    e.getOfferLetterPath(), e.getNotes(), e.getCreatedAt()
            );
        }
    }

    public PageResponse<EmployeeDto> list(Long departmentId, String status, String search, int page, int size, UserPrincipal principal) {
        Long scoped = resolveScopedDept(departmentId, principal);
        String st = (status == null || status.isBlank()) ? null : status.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();

        Specification<Employee> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (scoped != null) {
                predicates.add(cb.equal(root.get("department").get("id"), scoped));
            }
            if (st != null) {
                predicates.add(cb.equal(root.get("employmentStatus"), st));
            }
            if (q != null) {
                String pattern = "%" + q + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("employeeCode")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PageResponse.from(
                employeeRepository.findAll(
                        spec,
                        PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"))
                ).map(EmployeeDto::from)
        );
    }

    public EmployeeDto get(Long id, UserPrincipal principal) {
        Employee e = findScoped(id, principal);
        return EmployeeDto.from(e);
    }

    @Transactional
    public EmployeeDto convertFromCandidate(Long candidateId, Long offerLetterId, LocalDate joiningDateOverride, UserPrincipal principal) {
        OfferLetter offer;
        if (offerLetterId != null) {
            offer = offerRepository.findById(offerLetterId)
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Offer letter not found"));
        } else {
            List<OfferLetter> offers = offerRepository.findByCandidateIdOrderByCreatedAtDesc(candidateId);
            offer = offers.stream()
                    .filter(o -> "ACCEPTED".equals(o.getAcceptanceStatus()) || "ACCEPTED".equals(o.getStatus()))
                    .findFirst()
                    .orElseThrow(() -> new Exceptions.BadRequestException("No accepted offer letter found for this candidate"));
        }

        if (!"ACCEPTED".equals(offer.getAcceptanceStatus()) && !"ACCEPTED".equals(offer.getStatus())) {
            throw new Exceptions.BadRequestException("Candidate must have an ACCEPTED offer before converting to employee");
        }
        if (employeeRepository.existsByOfferLetterId(offer.getId())) {
            throw new Exceptions.DuplicateResourceException("An employee record already exists for offer " + offer.getOfferNumber());
        }

        Candidate cand = offer.getCandidate();
        Employee emp = new Employee();
        String empCode = (offer.getEmployeeCode() != null && !offer.getEmployeeCode().isBlank()
                && !employeeRepository.existsByEmployeeCode(offer.getEmployeeCode()))
                ? offer.getEmployeeCode()
                : sequenceService.nextEmployeeCode();
        emp.setEmployeeCode(empCode);
        emp.setCandidate(cand);
        emp.setOfferLetter(offer);
        emp.setFullName(cand.getFullName());
        emp.setEmail(cand.getEmail());
        emp.setPhone(cand.getPhone());
        emp.setAddress(cand.getAddress());
        emp.setDepartment(offer.getDepartment());
        emp.setDesignation(offer.getDesignation());
        emp.setCustomDesignation(offer.getCustomDesignation());
        emp.setEmploymentType(offer.getEmploymentType());
        emp.setJoiningDate(joiningDateOverride != null ? joiningDateOverride : offer.getJoiningDate());
        emp.setWorkMode(offer.getWorkMode());
        emp.setWorkLocation(offer.getWorkLocation());
        emp.setReportingManager(offer.getReportingManager() != null ? offer.getReportingManager() : offer.getReportingAuthority());
        emp.setCompensationSnapshotJson(offer.getCompensationSnapshotJson());
        emp.setEmploymentStatus("ACTIVE");
        emp.setOfferLetterPath(offer.getPdfPath());
        emp.setCreatedBy(principal != null ? principal.getId() : null);
        emp = employeeRepository.save(emp);

        cand.setStatus("ONBOARDED");
        offer.setOnboardingCompleted(true);
        if (offer.getOnboardingCompletedAt() == null) offer.setOnboardingCompletedAt(Instant.now());
        offerRepository.save(offer);

        auditService.log("EMPLOYEE_CREATED", "EMPLOYEE", emp.getId(),
                "Converted candidate " + cand.getCandidateCode() + " to employee " + emp.getEmployeeCode(), null);
        return EmployeeDto.from(emp);
    }

    @Transactional
    public EmployeeDto update(Long id, String employmentStatus, String workLocation, String reportingManager, String notes, UserPrincipal principal) {
        Employee e = findScoped(id, principal);
        if (employmentStatus != null && !employmentStatus.isBlank()) {
            if (!VALID_STATUSES.contains(employmentStatus)) {
                throw new Exceptions.BadRequestException("Invalid employment status: " + employmentStatus);
            }
            e.setEmploymentStatus(employmentStatus);
        }
        if (workLocation != null) e.setWorkLocation(workLocation);
        if (reportingManager != null) e.setReportingManager(reportingManager);
        if (notes != null) e.setNotes(notes);
        e = employeeRepository.save(e);
        auditService.log("EMPLOYEE_UPDATED", "EMPLOYEE", e.getId(),
                "Updated employee " + e.getEmployeeCode() + " (" + e.getEmploymentStatus() + ")", null);
        return EmployeeDto.from(e);
    }

    private Employee findScoped(Long id, UserPrincipal principal) {
        Employee e = employeeRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Employee not found"));
        if (principal != null && principal.getScopedDepartmentCode() != null
                && !principal.getScopedDepartmentCode().equals(e.getDepartment().getCode())) {
            throw new Exceptions.ForbiddenOperationException("Access restricted to " + principal.getScopedDepartmentCode());
        }
        return e;
    }

    private Long resolveScopedDept(Long requestedDeptId, UserPrincipal principal) {
        if (principal == null || principal.getScopedDepartmentCode() == null) return requestedDeptId;
        Department dept = departmentRepository.findByCode(principal.getScopedDepartmentCode()).orElseThrow();
        if (requestedDeptId != null && !requestedDeptId.equals(dept.getId())) {
            throw new Exceptions.ForbiddenOperationException("Access restricted to " + dept.getCode());
        }
        return dept.getId();
    }
}
