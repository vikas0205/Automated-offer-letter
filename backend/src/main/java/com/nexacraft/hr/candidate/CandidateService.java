package com.nexacraft.hr.candidate;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.company.DocumentSequenceService;
import com.nexacraft.hr.company.FileStorageService;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import com.nexacraft.hr.notification.NotificationService;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class CandidateService {
    public static final Set<String> VALID_STATUSES = Set.of(
            "REGISTERED", "SCREENING", "INTERVIEW_SCHEDULED", "INTERVIEWED",
            "SELECTED", "REJECTED", "OFFER_DRAFTED", "PENDING_APPROVAL",
            "OFFER_ISSUED", "OFFER_ACCEPTED", "OFFER_DECLINED", "ONBOARDED"
    );

    private final CandidateRepository candidateRepository;
    private final CandidateDocumentRepository documentRepository;
    private final CandidateEducationRepository educationRepository;
    private final CandidateExperienceRepository experienceRepository;
    private final InterviewRecordRepository interviewRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final DocumentSequenceService sequenceService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public CandidateService(
            CandidateRepository candidateRepository,
            CandidateDocumentRepository documentRepository,
            CandidateEducationRepository educationRepository,
            CandidateExperienceRepository experienceRepository,
            InterviewRecordRepository interviewRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            DocumentSequenceService sequenceService,
            FileStorageService fileStorageService,
            NotificationService notificationService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.candidateRepository = candidateRepository;
        this.documentRepository = documentRepository;
        this.educationRepository = educationRepository;
        this.experienceRepository = experienceRepository;
        this.interviewRepository = interviewRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.sequenceService = sequenceService;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record EducationDto(String degree, String institution, String specialization, Integer graduationYear, String gradeOrPercentage) {}
    public record ExperienceDto(String companyName, String roleTitle, LocalDate startDate, LocalDate endDate, boolean currentlyWorking, String description) {}

    public record CandidateRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank String phone,
            String address,
            LocalDate dateOfBirth,
            @NotNull Long departmentId,
            Long designationId,
            String customDesignation,
            String qualification,
            String collegeUniversity,
            Integer graduationYear,
            BigDecimal experienceYears,
            String employmentPreference,
            String workMode,
            String availability,
            LocalDate availableJoiningDate,
            LocalDate registrationDate,
            String candidateSource,
            String status,
            String selectionStatus,
            String interviewFeedback,
            String additionalNotes,
            Map<String, Object> departmentProfile,
            List<EducationDto> educationList,
            List<ExperienceDto> experienceList
    ) {}

    public record InterviewRequest(
            @NotBlank String roundName,
            String interviewerName,
            Instant scheduledAt,
            Instant conductedAt,
            String mode,
            Integer rating,
            String feedback,
            String outcome
    ) {}

    public record CandidateDto(
            Long id,
            String candidateCode,
            String fullName,
            String email,
            String phone,
            String address,
            LocalDate dateOfBirth,
            Long departmentId,
            String departmentCode,
            String departmentName,
            String departmentThemeColor,
            Long designationId,
            String designationName,
            String customDesignation,
            String effectiveDesignation,
            String qualification,
            String collegeUniversity,
            Integer graduationYear,
            BigDecimal experienceYears,
            String employmentPreference,
            String workMode,
            String availability,
            LocalDate availableJoiningDate,
            LocalDate registrationDate,
            String candidateSource,
            String status,
            String selectionStatus,
            String interviewFeedback,
            String additionalNotes,
            Map<String, Object> departmentProfile,
            boolean archived,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record CandidateProfileDto(
            CandidateDto candidate,
            List<CandidateEducation> education,
            List<CandidateExperience> experience,
            List<CandidateDocument> documents,
            List<InterviewRecord> interviews
    ) {}

    public PageResponse<CandidateDto> search(
            boolean archived, Long departmentId, Long designationId, String status,
            LocalDate fromDate, LocalDate toDate, String search, int page, int size,
            UserPrincipal principal
    ) {
        Long scopedDeptId = resolveScopedDepartmentId(departmentId, principal);
        String st = (status == null || status.isBlank()) ? null : status.trim();
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();

        Specification<Candidate> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("archived"), archived));
            if (scopedDeptId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), scopedDeptId));
            }
            if (designationId != null) {
                predicates.add(cb.equal(root.get("designation").get("id"), designationId));
            }
            if (st != null) {
                predicates.add(cb.equal(root.get("status"), st));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("registrationDate"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("registrationDate"), toDate));
            }
            if (q != null) {
                String pattern = "%" + q + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("phone")), pattern),
                        cb.like(cb.lower(root.get("candidateCode")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        var result = candidateRepository.findAll(
                spec,
                PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toDto));
    }

    public Map<String, Object> checkDuplicate(String email, String phone, Long excludeId) {
        String normEmail = email != null ? email.trim().toLowerCase() : "";
        String normPhone = normalizePhone(phone);
        boolean emailExists = !normEmail.isBlank() && (excludeId == null
                ? candidateRepository.existsByEmailIgnoreCase(normEmail)
                : candidateRepository.existsByEmailIgnoreCaseAndIdNot(normEmail, excludeId));
        boolean phoneExists = !normPhone.isBlank() && (excludeId == null
                ? candidateRepository.existsByPhone(normPhone)
                : candidateRepository.existsByPhoneAndIdNot(normPhone, excludeId));
        return Map.of(
                "duplicate", emailExists || phoneExists,
                "emailExists", emailExists,
                "phoneExists", phoneExists
        );
    }

    public CandidateProfileDto getProfile(Long id, UserPrincipal principal) {
        Candidate c = findScoped(id, principal);
        return new CandidateProfileDto(
                toDto(c),
                educationRepository.findByCandidateIdOrderByGraduationYearDesc(id),
                experienceRepository.findByCandidateIdOrderByStartDateDesc(id),
                documentRepository.findByCandidateIdOrderByCreatedAtDesc(id),
                interviewRepository.findByCandidateIdOrderByCreatedAtDesc(id)
        );
    }

    @Transactional
    public CandidateDto create(CandidateRequest req, UserPrincipal principal) {
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        enforceDeptAccess(dept, principal);

        String normEmail = req.email().trim().toLowerCase();
        String normPhone = normalizePhone(req.phone());
        if (candidateRepository.existsByEmailIgnoreCase(normEmail)) {
            throw new Exceptions.DuplicateResourceException("A candidate with email " + normEmail + " is already registered.");
        }
        if (candidateRepository.existsByPhone(normPhone)) {
            throw new Exceptions.DuplicateResourceException("A candidate with phone " + normPhone + " is already registered.");
        }

        Candidate c = new Candidate();
        c.setCandidateCode(sequenceService.nextCandidateCode());
        applyRequest(c, req, dept, normEmail, normPhone);
        c.setCreatedBy(principal != null ? principal.getId() : null);
        c = candidateRepository.save(c);

        replaceNestedEducationAndExperience(c.getId(), req.educationList(), req.experienceList());

        auditService.log("CANDIDATE_REGISTERED", "CANDIDATE", c.getId(),
                "Registered candidate " + c.getCandidateCode() + " - " + c.getFullName() + " (" + dept.getName() + ")", null);
        notificationService.notifyRole("HR_ADMIN", "CANDIDATE_REGISTERED",
                "New Candidate Registered",
                c.getFullName() + " (" + c.getCandidateCode() + ") registered in " + dept.getName(),
                "CANDIDATE", c.getId());

        return toDto(c);
    }

    @Transactional
    public CandidateDto update(Long id, CandidateRequest req, UserPrincipal principal) {
        Candidate c = findScoped(id, principal);
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        enforceDeptAccess(dept, principal);

        String normEmail = req.email().trim().toLowerCase();
        String normPhone = normalizePhone(req.phone());
        if (candidateRepository.existsByEmailIgnoreCaseAndIdNot(normEmail, id)) {
            throw new Exceptions.DuplicateResourceException("Another candidate already uses email " + normEmail);
        }
        if (candidateRepository.existsByPhoneAndIdNot(normPhone, id)) {
            throw new Exceptions.DuplicateResourceException("Another candidate already uses phone " + normPhone);
        }

        String previousStatus = c.getStatus();
        applyRequest(c, req, dept, normEmail, normPhone);
        c = candidateRepository.save(c);
        replaceNestedEducationAndExperience(c.getId(), req.educationList(), req.experienceList());

        if (!Objects.equals(previousStatus, c.getStatus()) && "SELECTED".equals(c.getStatus())) {
            notificationService.notifyRole("HR_ADMIN", "CANDIDATE_SELECTED",
                    "Candidate Selected",
                    c.getFullName() + " (" + c.getCandidateCode() + ") has been marked SELECTED in " + dept.getName(),
                    "CANDIDATE", c.getId());
        }

        auditService.log("CANDIDATE_UPDATED", "CANDIDATE", c.getId(),
                "Updated candidate " + c.getCandidateCode() + " (" + c.getStatus() + ")", null);
        return toDto(c);
    }

    @Transactional
    public CandidateDto updateStatus(Long id, String status, String feedback, UserPrincipal principal) {
        if (!VALID_STATUSES.contains(status)) {
            throw new Exceptions.BadRequestException("Invalid candidate status: " + status);
        }
        Candidate c = findScoped(id, principal);
        c.setStatus(status);
        if ("SELECTED".equals(status)) c.setSelectionStatus("SELECTED");
        else if ("REJECTED".equals(status)) c.setSelectionStatus("REJECTED");
        if (feedback != null) c.setInterviewFeedback(feedback);
        c = candidateRepository.save(c);

        if ("SELECTED".equals(status)) {
            notificationService.notifyRole("HR_ADMIN", "CANDIDATE_SELECTED",
                    "Candidate Selected",
                    c.getFullName() + " (" + c.getCandidateCode() + ") selected for " + c.getEffectiveDesignation(),
                    "CANDIDATE", c.getId());
        }
        auditService.log("CANDIDATE_STATUS_CHANGED", "CANDIDATE", c.getId(),
                "Candidate " + c.getCandidateCode() + " moved to " + status, null);
        return toDto(c);
    }

    @Transactional
    public CandidateDto archive(Long id, boolean archived, UserPrincipal principal) {
        Candidate c = findScoped(id, principal);
        c.setArchived(archived);
        c.setArchivedAt(archived ? Instant.now() : null);
        c = candidateRepository.save(c);
        auditService.log(archived ? "CANDIDATE_ARCHIVED" : "CANDIDATE_RESTORED", "CANDIDATE", c.getId(),
                (archived ? "Archived" : "Restored") + " candidate " + c.getCandidateCode(), null);
        return toDto(c);
    }

    @Transactional
    public CandidateDocument uploadDocument(Long candidateId, String documentType, MultipartFile file, UserPrincipal principal) {
        Candidate c = findScoped(candidateId, principal);
        String storedPath = fileStorageService.storeUploadedFile(file, "uploads", false);
        CandidateDocument doc = new CandidateDocument();
        doc.setCandidateId(c.getId());
        doc.setDocumentType(documentType != null && !documentType.isBlank() ? documentType : "SUPPORTING_DOC");
        doc.setFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document");
        doc.setStoredPath(storedPath);
        doc.setContentType(file.getContentType());
        doc.setFileSize(file.getSize());
        doc.setUploadedBy(principal != null ? principal.getId() : null);
        doc = documentRepository.save(doc);

        auditService.log("CANDIDATE_DOC_UPLOADED", "CANDIDATE", c.getId(),
                "Uploaded document " + doc.getFileName() + " for " + c.getCandidateCode(), null);
        return doc;
    }

    public CandidateDocument getDocument(Long docId, UserPrincipal principal) {
        CandidateDocument doc = documentRepository.findById(docId)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Document not found"));
        findScoped(doc.getCandidateId(), principal);
        return doc;
    }

    public Resource loadDocumentResource(CandidateDocument doc) {
        return fileStorageService.loadAsResource(doc.getStoredPath());
    }

    @Transactional
    public InterviewRecord addInterview(Long candidateId, InterviewRequest req, UserPrincipal principal) {
        Candidate c = findScoped(candidateId, principal);
        InterviewRecord ir = new InterviewRecord();
        ir.setCandidateId(c.getId());
        ir.setRoundName(req.roundName());
        ir.setInterviewerName(req.interviewerName());
        ir.setScheduledAt(req.scheduledAt());
        ir.setConductedAt(req.conductedAt());
        ir.setMode(req.mode());
        ir.setRating(req.rating());
        ir.setFeedback(req.feedback());
        ir.setOutcome(req.outcome() != null ? req.outcome() : "SCHEDULED");
        ir.setCreatedBy(principal != null ? principal.getId() : null);
        ir = interviewRepository.save(ir);

        if ("SCHEDULED".equals(ir.getOutcome()) && ("REGISTERED".equals(c.getStatus()) || "SCREENING".equals(c.getStatus()))) {
            c.setStatus("INTERVIEW_SCHEDULED");
            candidateRepository.save(c);
        } else if ("PASSED".equals(ir.getOutcome()) || "FAILED".equals(ir.getOutcome())) {
            c.setStatus("INTERVIEWED");
            if (req.feedback() != null) c.setInterviewFeedback(req.feedback());
            candidateRepository.save(c);
        }

        auditService.log("INTERVIEW_RECORDED", "CANDIDATE", c.getId(),
                "Interview round '" + ir.getRoundName() + "' (" + ir.getOutcome() + ") for " + c.getCandidateCode(), null);
        return ir;
    }

    @Transactional
    public InterviewRecord updateInterview(Long interviewId, InterviewRequest req, UserPrincipal principal) {
        InterviewRecord ir = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Interview record not found"));
        Candidate c = findScoped(ir.getCandidateId(), principal);
        ir.setRoundName(req.roundName());
        ir.setInterviewerName(req.interviewerName());
        ir.setScheduledAt(req.scheduledAt());
        ir.setConductedAt(req.conductedAt());
        ir.setMode(req.mode());
        ir.setRating(req.rating());
        ir.setFeedback(req.feedback());
        if (req.outcome() != null) ir.setOutcome(req.outcome());
        ir = interviewRepository.save(ir);

        if ("SELECTED".equals(ir.getOutcome())) {
            c.setStatus("SELECTED");
            c.setSelectionStatus("SELECTED");
            if (req.feedback() != null) c.setInterviewFeedback(req.feedback());
            candidateRepository.save(c);
        }
        return ir;
    }

    public Candidate findScoped(Long id, UserPrincipal principal) {
        Candidate c = candidateRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Candidate not found"));
        enforceDeptAccess(c.getDepartment(), principal);
        return c;
    }

    private void applyRequest(Candidate c, CandidateRequest req, Department dept, String normEmail, String normPhone) {
        c.setFullName(req.fullName().trim());
        c.setEmail(normEmail);
        c.setPhone(normPhone);
        c.setAddress(req.address());
        c.setDateOfBirth(req.dateOfBirth());
        c.setDepartment(dept);
        if (req.designationId() != null) {
            Designation des = designationRepository.findById(req.designationId())
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found"));
            c.setDesignation(des);
        } else {
            c.setDesignation(null);
        }
        c.setCustomDesignation(req.customDesignation());
        c.setQualification(req.qualification());
        c.setCollegeUniversity(req.collegeUniversity());
        c.setGraduationYear(req.graduationYear());
        c.setExperienceYears(req.experienceYears() != null ? req.experienceYears() : BigDecimal.ZERO);
        c.setEmploymentPreference(req.employmentPreference());
        c.setWorkMode(req.workMode());
        c.setAvailability(req.availability());
        c.setAvailableJoiningDate(req.availableJoiningDate());
        c.setRegistrationDate(req.registrationDate() != null ? req.registrationDate() : LocalDate.now());
        c.setCandidateSource(req.candidateSource());
        if (req.status() != null && !req.status().isBlank()) {
            if (!VALID_STATUSES.contains(req.status())) {
                throw new Exceptions.BadRequestException("Invalid status: " + req.status());
            }
            c.setStatus(req.status());
        }
        if (req.selectionStatus() != null) c.setSelectionStatus(req.selectionStatus());
        c.setInterviewFeedback(req.interviewFeedback());
        c.setAdditionalNotes(req.additionalNotes());
        if (req.departmentProfile() != null) {
            try {
                c.setDepartmentProfileJson(objectMapper.writeValueAsString(req.departmentProfile()));
            } catch (Exception e) {
                throw new Exceptions.BadRequestException("Invalid department profile data");
            }
        }
    }

    private void replaceNestedEducationAndExperience(Long candidateId, List<EducationDto> edus, List<ExperienceDto> exps) {
        if (edus != null) {
            educationRepository.deleteByCandidateId(candidateId);
            for (EducationDto dto : edus) {
                if (dto.degree() != null && !dto.degree().isBlank()) {
                    CandidateEducation ed = new CandidateEducation();
                    ed.setCandidateId(candidateId);
                    ed.setDegree(dto.degree());
                    ed.setInstitution(dto.institution() != null ? dto.institution() : "");
                    ed.setSpecialization(dto.specialization());
                    ed.setGraduationYear(dto.graduationYear());
                    ed.setGradeOrPercentage(dto.gradeOrPercentage());
                    educationRepository.save(ed);
                }
            }
        }
        if (exps != null) {
            experienceRepository.deleteByCandidateId(candidateId);
            for (ExperienceDto dto : exps) {
                if (dto.companyName() != null && !dto.companyName().isBlank()) {
                    CandidateExperience ex = new CandidateExperience();
                    ex.setCandidateId(candidateId);
                    ex.setCompanyName(dto.companyName());
                    ex.setRoleTitle(dto.roleTitle() != null ? dto.roleTitle() : "");
                    ex.setStartDate(dto.startDate());
                    ex.setEndDate(dto.endDate());
                    ex.setCurrentlyWorking(dto.currentlyWorking());
                    ex.setDescription(dto.description());
                    experienceRepository.save(ex);
                }
            }
        }
    }

    private Long resolveScopedDepartmentId(Long requestedDeptId, UserPrincipal principal) {
        if (principal == null) return requestedDeptId;
        String scopedCode = principal.getScopedDepartmentCode();
        if (scopedCode == null) return requestedDeptId;
        Department scopedDept = departmentRepository.findByCode(scopedCode)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found: " + scopedCode));
        if (requestedDeptId != null && !requestedDeptId.equals(scopedDept.getId())) {
            throw new Exceptions.ForbiddenOperationException("You do not have access to another department's records");
        }
        return scopedDept.getId();
    }

    private void enforceDeptAccess(Department dept, UserPrincipal principal) {
        if (principal == null) return;
        String scoped = principal.getScopedDepartmentCode();
        if (scoped != null && !scoped.equals(dept.getCode())) {
            throw new Exceptions.ForbiddenOperationException("Access restricted to " + scoped + " department");
        }
    }

    private String normalizePhone(String phone) {
        if (phone == null) return "";
        return phone.trim().replaceAll("\\s+", "");
    }

    public CandidateDto toDto(Candidate c) {
        Map<String, Object> profile = Map.of();
        if (c.getDepartmentProfileJson() != null && !c.getDepartmentProfileJson().isBlank()) {
            try {
                profile = objectMapper.readValue(c.getDepartmentProfileJson(), new TypeReference<>() {});
            } catch (Exception ignored) {}
        }
        return new CandidateDto(
                c.getId(), c.getCandidateCode(), c.getFullName(), c.getEmail(), c.getPhone(), c.getAddress(),
                c.getDateOfBirth(), c.getDepartment().getId(), c.getDepartment().getCode(),
                c.getDepartment().getName(), c.getDepartment().getThemeColor(),
                c.getDesignation() != null ? c.getDesignation().getId() : null,
                c.getDesignation() != null ? c.getDesignation().getName() : null,
                c.getCustomDesignation(), c.getEffectiveDesignation(),
                c.getQualification(), c.getCollegeUniversity(), c.getGraduationYear(),
                c.getExperienceYears(), c.getEmploymentPreference(), c.getWorkMode(),
                c.getAvailability(), c.getAvailableJoiningDate(), c.getRegistrationDate(),
                c.getCandidateSource(), c.getStatus(), c.getSelectionStatus(),
                c.getInterviewFeedback(), c.getAdditionalNotes(), profile,
                c.isArchived(), c.getCreatedAt(), c.getUpdatedAt()
        );
    }
}
