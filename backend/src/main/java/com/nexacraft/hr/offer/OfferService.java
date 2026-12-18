package com.nexacraft.hr.offer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.candidate.CandidateRepository;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.company.CompanySettings;
import com.nexacraft.hr.company.CompanySettingsRepository;
import com.nexacraft.hr.company.DocumentSequenceService;
import com.nexacraft.hr.company.FileStorageService;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import com.nexacraft.hr.document.ApachePoiDocxOfferGenerator;
import com.nexacraft.hr.document.OfferDocumentModels;
import com.nexacraft.hr.document.OfferDocumentRenderer;
import com.nexacraft.hr.document.OpenPdfOfferGenerator;
import com.nexacraft.hr.employee.Employee;
import com.nexacraft.hr.employee.EmployeeRepository;
import com.nexacraft.hr.notification.NotificationService;
import com.nexacraft.hr.security.UserPrincipal;
import com.nexacraft.hr.template.OfferLetterTemplate;
import com.nexacraft.hr.template.OfferLetterTemplateRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class OfferService {
    private static final Set<String> IMMUTABLE_STATUSES = Set.of("ISSUED", "SENT", "ACCEPTED", "DECLINED", "EXPIRED", "REVOKED");

    private final OfferLetterRepository offerRepository;
    private final ApprovalWorkflowRepository workflowRepository;
    private final ApprovalHistoryRepository historyRepository;
    private final DocumentVersionRepository versionRepository;
    private final CandidateRepository candidateRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final OfferLetterTemplateRepository templateRepository;
    private final CompanySettingsRepository companySettingsRepository;
    private final DocumentSequenceService sequenceService;
    private final FileStorageService fileStorageService;
    private final OfferDocumentRenderer renderer;
    private final OpenPdfOfferGenerator pdfGenerator;
    private final ApachePoiDocxOfferGenerator docxGenerator;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public OfferService(
            OfferLetterRepository offerRepository,
            ApprovalWorkflowRepository workflowRepository,
            ApprovalHistoryRepository historyRepository,
            DocumentVersionRepository versionRepository,
            CandidateRepository candidateRepository,
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            OfferLetterTemplateRepository templateRepository,
            CompanySettingsRepository companySettingsRepository,
            DocumentSequenceService sequenceService,
            FileStorageService fileStorageService,
            OfferDocumentRenderer renderer,
            OpenPdfOfferGenerator pdfGenerator,
            ApachePoiDocxOfferGenerator docxGenerator,
            NotificationService notificationService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.offerRepository = offerRepository;
        this.workflowRepository = workflowRepository;
        this.historyRepository = historyRepository;
        this.versionRepository = versionRepository;
        this.candidateRepository = candidateRepository;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.templateRepository = templateRepository;
        this.companySettingsRepository = companySettingsRepository;
        this.sequenceService = sequenceService;
        this.fileStorageService = fileStorageService;
        this.renderer = renderer;
        this.pdfGenerator = pdfGenerator;
        this.docxGenerator = docxGenerator;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record OfferRequest(
            @NotNull(message = "Candidate is required") Long candidateId,
            @NotNull(message = "Department is required") Long departmentId,
            Long designationId,
            String customDesignation,
            Long templateId,
            @NotBlank(message = "Employment type is required") String employmentType,
            @NotBlank(message = "Work mode is required") String workMode,
            @NotNull(message = "Joining / Effective Date is required") LocalDate joiningDate,
            @NotBlank(message = "Work location is required") String workLocation,
            @NotBlank(message = "Working days are required") String workingDays,
            @NotBlank(message = "Working hours / shift is required") String workingHours,
            @NotBlank(message = "Reporting manager is required") String reportingManager,
            @NotBlank(message = "Reporting authority is required") String reportingAuthority,
            @NotBlank(message = "Probation period is required") String probationPeriod,
            String contractDuration,
            @NotBlank(message = "Notice period is required") String noticePeriod,
            @NotBlank(message = "Offer subject line is required") String subjectLine,
            @NotBlank(message = "Opening paragraph / introduction is required") String introText,
            LocalDate expiryDate,
            @NotNull OfferDocumentModels.CompensationSnapshot compensation,
            @NotNull List<OfferDocumentModels.ResponsibilityItem> responsibilities,
            @NotNull List<OfferDocumentModels.SectionItem> sections,
            OfferDocumentModels.StylingConfig styling,
            String renderedHtmlOverride,
            String changeNotes
    ) {}

    public record OfferDto(
            Long id,
            String offerNumber,
            String employeeCode,
            Long candidateId,
            String candidateCode,
            String candidateName,
            String candidateEmail,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String departmentThemeColor,
            Long designationId,
            String effectiveDesignation,
            Long templateId,
            Integer templateVersionUsed,
            String status,
            String acceptanceStatus,
            int currentVersion,
            String employmentType,
            String workMode,
            LocalDate joiningDate,
            String workLocation,
            String workingDays,
            String workingHours,
            String reportingManager,
            String reportingAuthority,
            String probationPeriod,
            String contractDuration,
            String noticePeriod,
            String subjectLine,
            String introText,
            OfferDocumentModels.CompensationSnapshot compensation,
            List<OfferDocumentModels.ResponsibilityItem> responsibilities,
            List<OfferDocumentModels.SectionItem> sections,
            OfferDocumentModels.StylingConfig styling,
            String renderedHtml,
            LocalDate offerIssueDate,
            LocalDate expiryDate,
            Instant acceptedAt,
            Instant declinedAt,
            String candidateComments,
            String signedOfferPath,
            boolean onboardingCompleted,
            Instant onboardingCompletedAt,
            boolean hasPdf,
            boolean hasDocx,
            Instant approvedAt,
            Instant issuedAt,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record OfferDetailDto(
            OfferDto offer,
            ApprovalWorkflow workflow,
            List<ApprovalHistory> history,
            List<DocumentVersion> versions
    ) {}

    public PageResponse<OfferDto> list(Long departmentId, String status, Long candidateId, String search, int page, int size, UserPrincipal principal) {
        Long scopedDeptId = resolveScopedDept(departmentId, principal);
        String st = (status == null || status.isBlank()) ? null : status.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();

        Specification<OfferLetter> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (scopedDeptId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), scopedDeptId));
            }
            if (st != null) {
                predicates.add(cb.equal(root.get("status"), st));
            }
            if (candidateId != null) {
                predicates.add(cb.equal(root.get("candidate").get("id"), candidateId));
            }
            if (q != null) {
                String pattern = "%" + q + "%";
                var candJoin = root.join("candidate");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("offerNumber")), pattern),
                        cb.like(cb.lower(candJoin.get("fullName")), pattern),
                        cb.like(cb.lower(candJoin.get("email")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PageResponse.from(
                offerRepository.findAll(
                        spec,
                        PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"))
                ).map(this::toDto)
        );
    }

    public OfferDetailDto getDetail(Long id, UserPrincipal principal) {
        OfferLetter o = findScoped(id, principal);
        return new OfferDetailDto(
                toDto(o),
                workflowRepository.findByOfferLetterId(id).orElse(null),
                historyRepository.findByOfferLetterIdOrderByCreatedAtDesc(id),
                versionRepository.findByOfferLetterIdOrderByVersionNumberDesc(id)
        );
    }

    @Transactional
    public OfferDto createDraft(OfferRequest req, UserPrincipal principal, String baseApiUrl) {
        Candidate candidate = candidateRepository.findById(req.candidateId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Candidate not found"));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        enforceDeptAccess(dept, principal);

        OfferLetter o = new OfferLetter();
        o.setOfferNumber(sequenceService.nextOfferNumber(dept.getCode()));
        String empCode = employeeRepository.findFirstByCandidateIdOrderByCreatedAtDesc(candidate.getId())
                .map(Employee::getEmployeeCode)
                .orElseGet(sequenceService::nextEmployeeCode);
        o.setEmployeeCode(empCode);
        o.setCandidate(candidate);
        o.setDepartment(dept);
        o.setStatus("DRAFT");
        o.setAcceptanceStatus("PENDING");
        o.setCurrentVersion(1);
        o.setCreatedBy(principal != null ? principal.getId() : null);

        applyRequest(o, req, baseApiUrl);
        o = offerRepository.save(o);

        if ("REGISTERED".equals(candidate.getStatus()) || "SCREENING".equals(candidate.getStatus())
                || "INTERVIEWED".equals(candidate.getStatus()) || "SELECTED".equals(candidate.getStatus())) {
            candidate.setStatus("OFFER_DRAFTED");
            candidateRepository.save(candidate);
        }

        saveDocumentVersion(o, "Initial draft created");
        recordHistory(o, "DRAFT_CREATED", principal, "Initial offer draft created");

        auditService.log("OFFER_DRAFT_CREATED", "OFFER_LETTER", o.getId(),
                "Created draft offer " + o.getOfferNumber() + " for " + candidate.getFullName(), null);
        notificationService.notifyRole("HR_ADMIN", "OFFER_GENERATED",
                "Offer Letter Draft Created",
                "Draft " + o.getOfferNumber() + " created for " + candidate.getFullName() + " (" + dept.getName() + ")",
                "OFFER_LETTER", o.getId());

        return toDto(o);
    }

    @Transactional
    public OfferDto updateDraft(Long id, OfferRequest req, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = findScoped(id, principal);
        if (IMMUTABLE_STATUSES.contains(o.getStatus())) {
            throw new Exceptions.ForbiddenOperationException("Issued or finalized offer letters cannot be modified");
        }

        boolean wasApproved = "APPROVED".equals(o.getStatus());
        o.setCurrentVersion(o.getCurrentVersion() + 1);
        if (wasApproved || "REJECTED".equals(o.getStatus())) {
            o.setStatus("DRAFT");
            o.setApprovedBy(null);
            o.setApprovedAt(null);
        }
        applyRequest(o, req, baseApiUrl);
        o = offerRepository.save(o);

        String note = req.changeNotes() != null && !req.changeNotes().isBlank()
                ? req.changeNotes()
                : (wasApproved ? "Modified after approval; reset to DRAFT for re-approval" : "Updated draft v" + o.getCurrentVersion());
        saveDocumentVersion(o, note);
        recordHistory(o, wasApproved ? "REVISED_AFTER_APPROVAL" : "DRAFT_UPDATED", principal, note);
        auditService.log("OFFER_UPDATED", "OFFER_LETTER", o.getId(), "Updated offer " + o.getOfferNumber() + " to v" + o.getCurrentVersion(), null);
        return toDto(o);
    }

    public Map<String, String> generateLivePreview(OfferRequest req, String baseApiUrl) {
        Candidate candidate = candidateRepository.findById(req.candidateId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Candidate not found"));
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        OfferLetter temp = new OfferLetter();
        temp.setOfferNumber("PREVIEW-" + dept.getCode());
        String previewEmpCode = employeeRepository.findFirstByCandidateIdOrderByCreatedAtDesc(candidate.getId())
                .map(Employee::getEmployeeCode)
                .orElse("NC-OFF-" + LocalDate.now().getYear() + "-XXXX");
        temp.setEmployeeCode(previewEmpCode);
        temp.setCandidate(candidate);
        temp.setDepartment(dept);
        if (req.designationId() != null) {
            temp.setDesignation(designationRepository.findById(req.designationId()).orElse(null));
        }
        temp.setCustomDesignation(req.customDesignation());
        temp.setEmploymentType(req.employmentType());
        temp.setWorkMode(req.workMode());
        temp.setJoiningDate(req.joiningDate());
        temp.setWorkLocation(req.workLocation());
        temp.setWorkingDays(req.workingDays());
        temp.setWorkingHours(req.workingHours());
        temp.setReportingManager(req.reportingManager());
        temp.setReportingAuthority(req.reportingAuthority());
        temp.setProbationPeriod(req.probationPeriod());
        temp.setContractDuration(req.contractDuration());
        temp.setNoticePeriod(req.noticePeriod());
        temp.setSubjectLine(req.subjectLine());
        temp.setIntroText(req.introText());
        temp.setCurrentVersion(1);
        CompanySettings settings = companySettingsRepository.findFirstByOrderByIdAsc().orElseThrow();
        String html = renderer.renderHtml(temp, settings, req.compensation(), req.responsibilities(), req.sections(), req.styling(), baseApiUrl);
        return Map.of("html", html);
    }

    @Transactional
    public OfferDto submitForApproval(Long id, Long assignedApproverId, String comments, UserPrincipal principal) {
        OfferLetter o = findScoped(id, principal);
        if (!"DRAFT".equals(o.getStatus()) && !"REJECTED".equals(o.getStatus())) {
            throw new Exceptions.BadRequestException("Only DRAFT or REJECTED offers can be submitted for approval");
        }
        o.setStatus("PENDING_APPROVAL");
        o = offerRepository.save(o);

        Candidate cand = o.getCandidate();
        cand.setStatus("PENDING_APPROVAL");
        candidateRepository.save(cand);

        ApprovalWorkflow wf = workflowRepository.findByOfferLetterId(o.getId()).orElseGet(ApprovalWorkflow::new);
        wf.setOfferLetterId(o.getId());
        wf.setCurrentStage("APPROVER_REVIEW");
        wf.setAssignedApproverId(assignedApproverId);
        wf.setSubmittedBy(principal.getId());
        wf.setSubmittedAt(Instant.now());
        wf.setStatus("PENDING_APPROVAL");
        workflowRepository.save(wf);

        recordHistory(o, "SUBMITTED_FOR_APPROVAL", principal, comments != null ? comments : "Submitted for management approval");
        auditService.log("OFFER_SUBMITTED", "OFFER_LETTER", o.getId(), "Submitted " + o.getOfferNumber() + " for approval", null);

        notificationService.notifyRole("APPROVER", "APPROVAL_REQUIRED",
                "Offer Approval Required",
                "Offer " + o.getOfferNumber() + " for " + cand.getFullName() + " requires approval.",
                "OFFER_LETTER", o.getId());
        notificationService.notifyRole("SUPER_ADMIN", "APPROVAL_REQUIRED",
                "Offer Approval Required",
                "Offer " + o.getOfferNumber() + " for " + cand.getFullName() + " is pending approval.",
                "OFFER_LETTER", o.getId());
        return toDto(o);
    }

    @Transactional
    public OfferDto approve(Long id, String comments, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = offerRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Offer letter not found"));
        if (!"PENDING_APPROVAL".equals(o.getStatus())) {
            throw new Exceptions.BadRequestException("Only PENDING_APPROVAL offers can be approved");
        }

        o.setStatus("APPROVED");
        o.setApprovedBy(principal.getId());
        o.setApprovedAt(Instant.now());
        if (o.getOfferIssueDate() == null) {
            o.setOfferIssueDate(LocalDate.now());
        }
        regenerateFiles(o, baseApiUrl);
        o = offerRepository.save(o);

        workflowRepository.findByOfferLetterId(o.getId()).ifPresent(wf -> {
            wf.setStatus("APPROVED");
            wf.setCurrentStage("APPROVED");
            workflowRepository.save(wf);
        });

        saveDocumentVersion(o, "Approved by " + principal.getFullName());
        recordHistory(o, "APPROVED", principal, comments != null ? comments : "Offer letter approved");
        auditService.log("OFFER_APPROVED", "OFFER_LETTER", o.getId(), "Approved offer " + o.getOfferNumber(), null);

        notificationService.notifyRole("HR_ADMIN", "OFFER_APPROVED",
                "Offer Letter Approved",
                "Offer " + o.getOfferNumber() + " for " + o.getCandidate().getFullName() + " has been approved.",
                "OFFER_LETTER", o.getId());
        return toDto(o);
    }

    @Transactional
    public OfferDto reject(Long id, String comments, UserPrincipal principal) {
        OfferLetter o = offerRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Offer letter not found"));
        if (!"PENDING_APPROVAL".equals(o.getStatus())) {
            throw new Exceptions.BadRequestException("Only PENDING_APPROVAL offers can be rejected");
        }
        if (comments == null || comments.isBlank()) {
            throw new Exceptions.BadRequestException("Rejection comments are required");
        }

        o.setStatus("REJECTED");
        o = offerRepository.save(o);

        workflowRepository.findByOfferLetterId(o.getId()).ifPresent(wf -> {
            wf.setStatus("REJECTED");
            wf.setCurrentStage("REVISION_REQUIRED");
            workflowRepository.save(wf);
        });

        recordHistory(o, "REJECTED", principal, comments);
        auditService.log("OFFER_REJECTED", "OFFER_LETTER", o.getId(), "Rejected offer " + o.getOfferNumber() + ": " + comments, null);

        if (o.getCreatedBy() != null) {
            notificationService.notifyUser(o.getCreatedBy(), "OFFER_REJECTED",
                    "Offer Letter Rejected",
                    "Offer " + o.getOfferNumber() + " was rejected: " + comments,
                    "OFFER_LETTER", o.getId());
        }
        return toDto(o);
    }

    @Transactional
    public OfferDto generateDocuments(Long id, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = findScoped(id, principal);
        regenerateFiles(o, baseApiUrl);
        o = offerRepository.save(o);
        saveDocumentVersion(o, "Regenerated PDF & DOCX files");
        return toDto(o);
    }

    @Transactional
    public OfferDto issue(Long id, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = offerRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Offer letter not found"));
        if (!"APPROVED".equals(o.getStatus())) {
            throw new Exceptions.ForbiddenOperationException("Only APPROVED offer letters can be officially issued");
        }

        o.setOfferIssueDate(LocalDate.now());
        regenerateFiles(o, baseApiUrl);
        o.setStatus("ISSUED");
        o.setIssuedBy(principal.getId());
        o.setIssuedAt(Instant.now());
        o = offerRepository.save(o);

        Candidate c = o.getCandidate();
        c.setStatus("OFFER_ISSUED");
        candidateRepository.save(c);

        saveDocumentVersion(o, "Officially issued as " + o.getOfferNumber());
        recordHistory(o, "ISSUED", principal, "Official offer letter issued");
        auditService.log("OFFER_ISSUED", "OFFER_LETTER", o.getId(), "Issued official offer " + o.getOfferNumber(), null);

        notificationService.notifyRole("HR_ADMIN", "OFFER_ISSUED",
                "Offer Letter Issued",
                "Official offer " + o.getOfferNumber() + " issued to " + c.getFullName(),
                "OFFER_LETTER", o.getId());
        notificationService.sendEmailIfEnabled(
                c.getEmail(),
                "NexaCraft Private Limited - Offer Letter (" + o.getOfferNumber() + ")",
                "Dear " + c.getFullName() + ",\n\nPlease find your official offer letter (" + o.getOfferNumber() + ") for the role of "
                        + o.getEffectiveDesignation() + ".\n\nRegards,\nNexaCraft HR"
        );
        return toDto(o);
    }

    @Transactional
    public OfferDto recordAcceptance(Long id, String acceptanceStatus, String comments, boolean markOnboardingComplete, UserPrincipal principal) {
        OfferLetter o = findScoped(id, principal);
        if (!Set.of("ISSUED", "SENT", "ACCEPTED", "DECLINED").contains(o.getStatus())) {
            throw new Exceptions.BadRequestException("Acceptance can only be recorded after an offer is issued");
        }
        if (!Set.of("ACCEPTED", "DECLINED", "EXPIRED", "PENDING").contains(acceptanceStatus)) {
            throw new Exceptions.BadRequestException("Invalid acceptance status: " + acceptanceStatus);
        }

        o.setAcceptanceStatus(acceptanceStatus);
        o.setCandidateComments(comments);
        Candidate cand = o.getCandidate();

        if ("ACCEPTED".equals(acceptanceStatus)) {
            o.setStatus("ACCEPTED");
            if (o.getAcceptedAt() == null) o.setAcceptedAt(Instant.now());
            cand.setStatus(markOnboardingComplete ? "ONBOARDED" : "OFFER_ACCEPTED");
            notificationService.notifyRole("HR_ADMIN", "OFFER_ACCEPTED",
                    "Offer Accepted",
                    cand.getFullName() + " accepted offer " + o.getOfferNumber(),
                    "OFFER_LETTER", o.getId());
        } else if ("DECLINED".equals(acceptanceStatus)) {
            o.setStatus("DECLINED");
            o.setDeclinedAt(Instant.now());
            cand.setStatus("OFFER_DECLINED");
            notificationService.notifyRole("HR_ADMIN", "OFFER_DECLINED",
                    "Offer Declined",
                    cand.getFullName() + " declined offer " + o.getOfferNumber(),
                    "OFFER_LETTER", o.getId());
        } else if ("EXPIRED".equals(acceptanceStatus)) {
            o.setStatus("EXPIRED");
        }

        if (markOnboardingComplete) {
            o.setOnboardingCompleted(true);
            o.setOnboardingCompletedAt(Instant.now());
        }
        candidateRepository.save(cand);
        o = offerRepository.save(o);
        recordHistory(o, "ACCEPTANCE_" + acceptanceStatus, principal, comments != null ? comments : "Acceptance updated to " + acceptanceStatus);
        auditService.log("OFFER_ACCEPTANCE_UPDATED", "OFFER_LETTER", o.getId(),
                "Offer " + o.getOfferNumber() + " acceptance set to " + acceptanceStatus, null);
        return toDto(o);
    }

    @Transactional
    public OfferDto uploadSignedCopy(Long id, MultipartFile file, UserPrincipal principal) {
        OfferLetter o = findScoped(id, principal);
        String stored = fileStorageService.storeUploadedFile(file, "uploads", false);
        o.setSignedOfferPath(stored);
        o = offerRepository.save(o);
        recordHistory(o, "SIGNED_COPY_UPLOADED", principal, "Manually uploaded signed offer copy (" + file.getOriginalFilename() + ")");
        auditService.log("OFFER_SIGNED_COPY_UPLOADED", "OFFER_LETTER", o.getId(),
                "Uploaded manual signed offer copy for " + o.getOfferNumber(), null);
        return toDto(o);
    }

    public Resource downloadPdf(Long id, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = findScoped(id, principal);
        if (!fileStorageService.exists(o.getPdfPath())) {
            regenerateFiles(o, baseApiUrl);
            offerRepository.save(o);
        }
        return fileStorageService.loadAsResource(o.getPdfPath());
    }

    public Resource downloadDocx(Long id, UserPrincipal principal, String baseApiUrl) {
        OfferLetter o = findScoped(id, principal);
        if (!fileStorageService.exists(o.getDocxPath())) {
            regenerateFiles(o, baseApiUrl);
            offerRepository.save(o);
        }
        return fileStorageService.loadAsResource(o.getDocxPath());
    }

    public Resource downloadSignedCopy(Long id, UserPrincipal principal) {
        OfferLetter o = findScoped(id, principal);
        if (o.getSignedOfferPath() == null || o.getSignedOfferPath().isBlank()) {
            throw new Exceptions.ResourceNotFoundException("No signed copy uploaded for this offer");
        }
        return fileStorageService.loadAsResource(o.getSignedOfferPath());
    }

    public List<DocumentVersion> getVersions(Long id, UserPrincipal principal) {
        findScoped(id, principal);
        return versionRepository.findByOfferLetterIdOrderByVersionNumberDesc(id);
    }

    private void regenerateFiles(OfferLetter o, String baseApiUrl) {
        CompanySettings settings = companySettingsRepository.findFirstByOrderByIdAsc().orElseThrow();
        OfferDocumentModels.CompensationSnapshot comp = readJson(o.getCompensationSnapshotJson(), new TypeReference<>() {});
        List<OfferDocumentModels.ResponsibilityItem> resps = readJson(o.getResponsibilitiesJson(), new TypeReference<>() {});
        List<OfferDocumentModels.SectionItem> secs = readJson(o.getSectionsJson(), new TypeReference<>() {});
        OfferDocumentModels.StylingConfig styling = o.getCustomStylingJson() != null
                ? readJson(o.getCustomStylingJson(), new TypeReference<>() {}) : null;

        o.setRenderedHtml(renderer.renderHtml(o, settings, comp, resps, secs, styling, baseApiUrl));
        byte[] pdfBytes = pdfGenerator.generatePdf(o, settings, comp, resps, secs, styling);
        byte[] docxBytes = docxGenerator.generateDocx(o, settings, comp, resps, secs, styling);
        String baseName = o.getOfferNumber() + "_v" + o.getCurrentVersion();
        o.setPdfPath(fileStorageService.storeGeneratedBytes(pdfBytes, "documents", baseName + ".pdf"));
        o.setDocxPath(fileStorageService.storeGeneratedBytes(docxBytes, "documents", baseName + ".docx"));
    }

    private void applyRequest(OfferLetter o, OfferRequest req, String baseApiUrl) {
        Designation des = req.designationId() != null ? designationRepository.findById(req.designationId()).orElse(null) : null;
        o.setDesignation(des);
        o.setCustomDesignation(req.customDesignation());
        o.setTemplateId(req.templateId());
        if (req.templateId() != null) {
            OfferLetterTemplate tpl = templateRepository.findById(req.templateId()).orElse(null);
            if (tpl != null) o.setTemplateVersionUsed(tpl.getCurrentVersion());
        }
        o.setEmploymentType(req.employmentType());
        o.setWorkMode(req.workMode());
        o.setJoiningDate(req.joiningDate());
        o.setWorkLocation(req.workLocation());
        o.setWorkingDays(req.workingDays());
        o.setWorkingHours(req.workingHours());
        o.setReportingManager(req.reportingManager());
        o.setReportingAuthority(req.reportingAuthority());
        o.setProbationPeriod(req.probationPeriod());
        o.setContractDuration(req.contractDuration());
        o.setNoticePeriod(req.noticePeriod());
        o.setSubjectLine(req.subjectLine());
        o.setIntroText(req.introText());
        o.setExpiryDate(req.expiryDate());

        try {
            o.setCompensationSnapshotJson(objectMapper.writeValueAsString(req.compensation()));
            o.setResponsibilitiesJson(objectMapper.writeValueAsString(req.responsibilities()));
            o.setSectionsJson(objectMapper.writeValueAsString(req.sections()));
            o.setCustomStylingJson(req.styling() != null ? objectMapper.writeValueAsString(req.styling()) : null);
        } catch (Exception e) {
            throw new Exceptions.BadRequestException("Failed to serialize offer document content");
        }

        if (req.renderedHtmlOverride() != null && !req.renderedHtmlOverride().isBlank()) {
            o.setRenderedHtml(req.renderedHtmlOverride());
        } else {
            CompanySettings settings = companySettingsRepository.findFirstByOrderByIdAsc().orElseThrow();
            o.setRenderedHtml(renderer.renderHtml(o, settings, req.compensation(), req.responsibilities(), req.sections(), req.styling(), baseApiUrl));
        }
    }

    private void saveDocumentVersion(OfferLetter o, String changeNotes) {
        DocumentVersion dv = versionRepository.findByOfferLetterIdAndVersionNumber(o.getId(), o.getCurrentVersion())
                .orElseGet(DocumentVersion::new);
        dv.setOfferLetterId(o.getId());
        dv.setVersionNumber(o.getCurrentVersion());
        dv.setStatusAtVersion(o.getStatus());
        try {
            dv.setSnapshotJson(objectMapper.writeValueAsString(Map.of(
                    "offerNumber", o.getOfferNumber(),
                    "status", o.getStatus(),
                    "designation", o.getEffectiveDesignation(),
                    "employmentType", o.getEmploymentType(),
                    "compensation", readJson(o.getCompensationSnapshotJson(), new TypeReference<Map<String, Object>>() {}),
                    "responsibilities", readJson(o.getResponsibilitiesJson(), new TypeReference<List<Object>>() {}),
                    "sections", readJson(o.getSectionsJson(), new TypeReference<List<Object>>() {})
            )));
        } catch (Exception e) {
            dv.setSnapshotJson("{}");
        }
        dv.setRenderedHtml(o.getRenderedHtml());
        dv.setPdfPath(o.getPdfPath());
        dv.setDocxPath(o.getDocxPath());
        dv.setCreatedBy(o.getCreatedBy());
        dv.setChangeNotes(changeNotes);
        versionRepository.save(dv);
    }

    private void recordHistory(OfferLetter o, String action, UserPrincipal actor, String comments) {
        ApprovalHistory h = new ApprovalHistory();
        h.setOfferLetterId(o.getId());
        h.setVersionNumber(o.getCurrentVersion());
        h.setAction(action);
        h.setActorId(actor != null ? actor.getId() : null);
        h.setActorName(actor != null ? actor.getFullName() : "System");
        h.setActorRole(actor != null ? String.join(",", actor.getRoleCodes()) : "SYSTEM");
        h.setComments(comments);
        historyRepository.save(h);
    }

    public OfferLetter findScoped(Long id, UserPrincipal principal) {
        OfferLetter o = offerRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Offer letter not found"));
        enforceDeptAccess(o.getDepartment(), principal);
        return o;
    }

    private Long resolveScopedDept(Long requestedDeptId, UserPrincipal principal) {
        if (principal == null) return requestedDeptId;
        String scoped = principal.getScopedDepartmentCode();
        if (scoped == null) return requestedDeptId;
        Department dept = departmentRepository.findByCode(scoped).orElseThrow();
        if (requestedDeptId != null && !requestedDeptId.equals(dept.getId())) {
            throw new Exceptions.ForbiddenOperationException("Access restricted to " + scoped);
        }
        return dept.getId();
    }

    private void enforceDeptAccess(Department dept, UserPrincipal principal) {
        if (principal == null) return;
        String scoped = principal.getScopedDepartmentCode();
        if (scoped != null && !scoped.equals(dept.getCode())) {
            throw new Exceptions.ForbiddenOperationException("Access restricted to " + scoped);
        }
    }

    private <T> T readJson(String json, TypeReference<T> ref) {
        try {
            return objectMapper.readValue(json, ref);
        } catch (Exception e) {
            throw new RuntimeException("Invalid JSON snapshot", e);
        }
    }

    public OfferDto toDto(OfferLetter o) {
        OfferDocumentModels.CompensationSnapshot comp = readJson(o.getCompensationSnapshotJson(), new TypeReference<>() {});
        List<OfferDocumentModels.ResponsibilityItem> resps = readJson(o.getResponsibilitiesJson(), new TypeReference<>() {});
        List<OfferDocumentModels.SectionItem> secs = readJson(o.getSectionsJson(), new TypeReference<>() {});
        OfferDocumentModels.StylingConfig styling = o.getCustomStylingJson() != null
                ? readJson(o.getCustomStylingJson(), new TypeReference<>() {}) : null;

        String resolvedEmpCode = o.getEmployeeCode();
        if (resolvedEmpCode == null || resolvedEmpCode.isBlank()) {
            resolvedEmpCode = employeeRepository.findByOfferLetterId(o.getId())
                    .map(Employee::getEmployeeCode)
                    .orElse(null);
        }

        return new OfferDto(
                o.getId(), o.getOfferNumber(), resolvedEmpCode,
                o.getCandidate().getId(), o.getCandidate().getCandidateCode(), o.getCandidate().getFullName(), o.getCandidate().getEmail(),
                o.getDepartment().getId(), o.getDepartment().getCode(), o.getDepartment().getName(), o.getDepartment().getThemeColor(),
                o.getDesignation() != null ? o.getDesignation().getId() : null, o.getEffectiveDesignation(),
                o.getTemplateId(), o.getTemplateVersionUsed(),
                o.getStatus(), o.getAcceptanceStatus(), o.getCurrentVersion(),
                o.getEmploymentType(), o.getWorkMode(), o.getJoiningDate(), o.getWorkLocation(),
                o.getWorkingDays(), o.getWorkingHours(), o.getReportingManager(), o.getReportingAuthority(),
                o.getProbationPeriod(), o.getContractDuration(), o.getNoticePeriod(),
                o.getSubjectLine(), o.getIntroText(),
                comp, resps, secs, styling, o.getRenderedHtml(),
                o.getOfferIssueDate(), o.getExpiryDate(),
                o.getAcceptedAt(), o.getDeclinedAt(), o.getCandidateComments(), o.getSignedOfferPath(),
                o.isOnboardingCompleted(), o.getOnboardingCompletedAt(),
                o.getPdfPath() != null && !o.getPdfPath().isBlank(),
                o.getDocxPath() != null && !o.getDocxPath().isBlank(),
                o.getApprovedAt(), o.getIssuedAt(), o.getCreatedAt(), o.getUpdatedAt()
        );
    }
}
