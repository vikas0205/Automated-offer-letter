package com.nexacraft.hr.dashboard;

import com.nexacraft.hr.audit.AuditLogRepository;
import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.candidate.CandidateRepository;
import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.employee.Employee;
import com.nexacraft.hr.employee.EmployeeRepository;
import com.nexacraft.hr.offer.OfferLetter;
import com.nexacraft.hr.offer.OfferLetterRepository;
import com.nexacraft.hr.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final CandidateRepository candidateRepository;
    private final DepartmentRepository departmentRepository;
    private final OfferLetterRepository offerRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogRepository auditLogRepository;

    public DashboardController(
            CandidateRepository candidateRepository,
            DepartmentRepository departmentRepository,
            OfferLetterRepository offerRepository,
            EmployeeRepository employeeRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.candidateRepository = candidateRepository;
        this.departmentRepository = departmentRepository;
        this.offerRepository = offerRepository;
        this.employeeRepository = employeeRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary(
            @RequestParam(required = false) Long departmentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        List<Department> allDepts = departmentRepository.findByActiveTrueOrderByIdAsc();
        Long scopedDeptId = resolveScopedDept(departmentId, principal, allDepts);

        List<Candidate> candidates = candidateRepository.findByArchivedFalseOrderByCreatedAtDesc().stream()
                .filter(c -> scopedDeptId == null || c.getDepartment().getId().equals(scopedDeptId))
                .toList();
        List<OfferLetter> offers = offerRepository.findAll().stream()
                .filter(o -> scopedDeptId == null || o.getDepartment().getId().equals(scopedDeptId))
                .toList();
        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(e -> scopedDeptId == null || e.getDepartment().getId().equals(scopedDeptId))
                .toList();

        long techCount = countDeptCandidates(candidates, "TECHNICAL");
        long hrCount = countDeptCandidates(candidates, "FREELANCE_HR");
        long telCount = countDeptCandidates(candidates, "TELECALLER");

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalCandidates", candidates.size());
        stats.put("technicalCandidates", techCount);
        stats.put("freelanceHrCandidates", hrCount);
        stats.put("telecallerCandidates", telCount);
        stats.put("candidatesUnderScreening", candidates.stream().filter(c -> "SCREENING".equals(c.getStatus())).count());
        stats.put("interviewScheduled", candidates.stream().filter(c -> "INTERVIEW_SCHEDULED".equals(c.getStatus())).count());
        stats.put("selectedCandidates", candidates.stream().filter(c -> "SELECTED".equals(c.getStatus())).count());
        stats.put("rejectedCandidates", candidates.stream().filter(c -> "REJECTED".equals(c.getStatus())).count());
        stats.put("pendingOfferLetters", offers.stream().filter(o -> "PENDING_APPROVAL".equals(o.getStatus()) || "DRAFT".equals(o.getStatus())).count());
        stats.put("approvedOfferLetters", offers.stream().filter(o -> "APPROVED".equals(o.getStatus())).count());
        stats.put("issuedOfferLetters", offers.stream().filter(o -> Set.of("ISSUED", "SENT", "ACCEPTED", "DECLINED").contains(o.getStatus())).count());
        stats.put("acceptedOffers", offers.stream().filter(o -> "ACCEPTED".equals(o.getAcceptanceStatus()) || "ACCEPTED".equals(o.getStatus())).count());
        stats.put("declinedOffers", offers.stream().filter(o -> "DECLINED".equals(o.getAcceptanceStatus()) || "DECLINED".equals(o.getStatus())).count());
        stats.put("totalEmployees", employees.size());
        stats.put("activeEmployees", employees.stream().filter(e -> "ACTIVE".equals(e.getEmploymentStatus())).count());

        // Recent feeds
        List<Map<String, Object>> recentCandidates = candidates.stream().limit(6).map(c -> Map.<String, Object>of(
                "id", c.getId(),
                "candidateCode", c.getCandidateCode(),
                "fullName", c.getFullName(),
                "departmentName", c.getDepartment().getName(),
                "departmentCode", c.getDepartment().getCode(),
                "designation", c.getEffectiveDesignation(),
                "status", c.getStatus(),
                "registrationDate", c.getRegistrationDate()
        )).toList();

        List<Map<String, Object>> recentOffers = offers.stream()
                .sorted(Comparator.comparing(OfferLetter::getCreatedAt).reversed())
                .limit(6)
                .map(this::offerBrief)
                .toList();

        List<Map<String, Object>> pendingApprovals = offers.stream()
                .filter(o -> "PENDING_APPROVAL".equals(o.getStatus()))
                .sorted(Comparator.comparing(OfferLetter::getUpdatedAt).reversed())
                .limit(6)
                .map(this::offerBrief)
                .toList();

        List<Map<String, Object>> recentlyAccepted = offers.stream()
                .filter(o -> "ACCEPTED".equals(o.getAcceptanceStatus()))
                .sorted(Comparator.comparing((OfferLetter o) -> o.getAcceptedAt() != null ? o.getAcceptedAt() : o.getUpdatedAt()).reversed())
                .limit(6)
                .map(this::offerBrief)
                .toList();

        LocalDate today = LocalDate.now();
        List<Map<String, Object>> upcomingJoining = offers.stream()
                .filter(o -> o.getJoiningDate() != null && !o.getJoiningDate().isBefore(today)
                        && Set.of("APPROVED", "ISSUED", "SENT", "ACCEPTED").contains(o.getStatus()))
                .sorted(Comparator.comparing(OfferLetter::getJoiningDate))
                .limit(6)
                .map(o -> Map.<String, Object>of(
                        "offerId", o.getId(),
                        "offerNumber", o.getOfferNumber(),
                        "candidateName", o.getCandidate().getFullName(),
                        "departmentName", o.getDepartment().getName(),
                        "designation", o.getEffectiveDesignation(),
                        "joiningDate", o.getJoiningDate(),
                        "status", o.getStatus()
                )).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("statistics", stats);
        result.put("recentCandidates", recentCandidates);
        result.put("recentOffers", recentOffers);
        result.put("pendingApprovals", pendingApprovals);
        result.put("recentlyAcceptedOffers", recentlyAccepted);
        result.put("upcomingJoiningDates", upcomingJoining);
        result.put("recentActivities", auditLogRepository.findTop10ByOrderByCreatedAtDesc());
        return ApiResponse.ok(result);
    }

    @GetMapping("/department-statistics")
    public ApiResponse<List<Map<String, Object>>> departmentStatistics() {
        List<Department> depts = departmentRepository.findByActiveTrueOrderByIdAsc();
        List<Candidate> candidates = candidateRepository.findByArchivedFalseOrderByCreatedAtDesc();
        List<OfferLetter> offers = offerRepository.findAll();
        List<Employee> employees = employeeRepository.findAll();

        List<Map<String, Object>> list = new ArrayList<>();
        for (Department d : depts) {
            long cCount = candidates.stream().filter(c -> c.getDepartment().getId().equals(d.getId())).count();
            long selCount = candidates.stream().filter(c -> c.getDepartment().getId().equals(d.getId()) && "SELECTED".equals(c.getStatus())).count();
            long oCount = offers.stream().filter(o -> o.getDepartment().getId().equals(d.getId())).count();
            long aCount = offers.stream().filter(o -> o.getDepartment().getId().equals(d.getId()) && "ACCEPTED".equals(o.getAcceptanceStatus())).count();
            long eCount = employees.stream().filter(e -> e.getDepartment().getId().equals(d.getId())).count();
            list.add(Map.of(
                    "departmentId", d.getId(),
                    "code", d.getCode(),
                    "name", d.getName(),
                    "themeColor", d.getThemeColor(),
                    "candidates", cCount,
                    "selected", selCount,
                    "offers", oCount,
                    "acceptedOffers", aCount,
                    "employees", eCount
            ));
        }
        return ApiResponse.ok(list);
    }

    @GetMapping("/recruitment-statistics")
    public ApiResponse<Map<String, Object>> recruitmentStatistics(@RequestParam(required = false) Long departmentId) {
        List<Candidate> candidates = candidateRepository.findByArchivedFalseOrderByCreatedAtDesc().stream()
                .filter(c -> departmentId == null || c.getDepartment().getId().equals(departmentId))
                .toList();
        List<OfferLetter> offers = offerRepository.findAll().stream()
                .filter(o -> departmentId == null || o.getDepartment().getId().equals(departmentId))
                .toList();
        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(e -> departmentId == null || e.getDepartment().getId().equals(departmentId))
                .toList();

        // Monthly series (last 6 months)
        DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("MMM yyyy");
        YearMonth now = YearMonth.now();
        List<Map<String, Object>> monthly = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            long reg = candidates.stream().filter(c -> c.getRegistrationDate() != null && YearMonth.from(c.getRegistrationDate()).equals(ym)).count();
            long sel = candidates.stream().filter(c -> c.getRegistrationDate() != null && YearMonth.from(c.getRegistrationDate()).equals(ym)
                    && Set.of("SELECTED", "OFFER_DRAFTED", "PENDING_APPROVAL", "OFFER_ISSUED", "OFFER_ACCEPTED", "ONBOARDED").contains(c.getStatus())).count();
            long off = offers.stream().filter(o -> YearMonth.from(o.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate()).equals(ym)).count();
            long acc = offers.stream().filter(o -> "ACCEPTED".equals(o.getAcceptanceStatus())
                    && YearMonth.from(o.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate()).equals(ym)).count();
            monthly.add(Map.of(
                    "month", ymFmt.format(ym),
                    "registered", reg,
                    "selected", sel,
                    "offersGenerated", off,
                    "offersAccepted", acc
            ));
        }

        // Candidate Status breakdown
        Map<String, Long> candidateStatuses = new LinkedHashMap<>();
        for (Candidate c : candidates) {
            candidateStatuses.merge(c.getStatus(), 1L, Long::sum);
        }

        // Offer Status breakdown
        Map<String, Long> offerStatuses = new LinkedHashMap<>();
        for (OfferLetter o : offers) {
            offerStatuses.merge(o.getStatus(), 1L, Long::sum);
        }

        // Employee Status breakdown
        Map<String, Long> employeeStatuses = new LinkedHashMap<>();
        for (Employee e : employees) {
            employeeStatuses.merge(e.getEmploymentStatus(), 1L, Long::sum);
        }

        return ApiResponse.ok(Map.of(
                "monthlyRecruitment", monthly,
                "candidateSelectionStats", candidateStatuses,
                "offerGenerationStats", offerStatuses,
                "offerAcceptanceStats", Map.of(
                        "PENDING", offers.stream().filter(o -> "PENDING".equals(o.getAcceptanceStatus())).count(),
                        "ACCEPTED", offers.stream().filter(o -> "ACCEPTED".equals(o.getAcceptanceStatus())).count(),
                        "DECLINED", offers.stream().filter(o -> "DECLINED".equals(o.getAcceptanceStatus())).count(),
                        "EXPIRED", offers.stream().filter(o -> "EXPIRED".equals(o.getAcceptanceStatus())).count()
                ),
                "employeeDistribution", employeeStatuses
        ));
    }

    private long countDeptCandidates(List<Candidate> candidates, String deptCode) {
        return candidates.stream().filter(c -> deptCode.equals(c.getDepartment().getCode())).count();
    }

    private Long resolveScopedDept(Long requested, UserPrincipal principal, List<Department> allDepts) {
        if (principal == null || principal.getScopedDepartmentCode() == null) return requested;
        return allDepts.stream()
                .filter(d -> d.getCode().equals(principal.getScopedDepartmentCode()))
                .map(Department::getId)
                .findFirst()
                .orElse(requested);
    }

    private Map<String, Object> offerBrief(OfferLetter o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("offerNumber", o.getOfferNumber());
        m.put("candidateName", o.getCandidate().getFullName());
        m.put("departmentName", o.getDepartment().getName());
        m.put("departmentCode", o.getDepartment().getCode());
        m.put("designation", o.getEffectiveDesignation());
        m.put("status", o.getStatus());
        m.put("acceptanceStatus", o.getAcceptanceStatus());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }
}
