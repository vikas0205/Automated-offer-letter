package com.nexacraft.hr.offer;

import com.nexacraft.hr.candidate.Candidate;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.Designation;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "offer_letters")
public class OfferLetter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "offer_number", nullable = false, unique = true, length = 60)
    private String offerNumber;

    @Column(name = "employee_code", length = 40)
    private String employeeCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @Column(name = "custom_designation", length = 150)
    private String customDesignation;

    @Column(name = "template_id")
    private Long templateId;

    @Column(name = "template_version_used")
    private Integer templateVersionUsed;

    @Column(nullable = false, length = 50)
    private String status = "DRAFT";

    @Column(name = "acceptance_status", nullable = false, length = 50)
    private String acceptanceStatus = "PENDING";

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Column(name = "employment_type", nullable = false, length = 80)
    private String employmentType;

    @Column(name = "work_mode", length = 80)
    private String workMode;

    @Column(name = "joining_date")
    private LocalDate joiningDate;

    @Column(name = "work_location", length = 200)
    private String workLocation;

    @Column(name = "working_days", length = 120)
    private String workingDays;

    @Column(name = "working_hours", length = 120)
    private String workingHours;

    @Column(name = "reporting_manager", length = 150)
    private String reportingManager;

    @Column(name = "reporting_authority", length = 150)
    private String reportingAuthority;

    @Column(name = "probation_period", length = 100)
    private String probationPeriod;

    @Column(name = "contract_duration", length = 100)
    private String contractDuration;

    @Column(name = "notice_period", length = 100)
    private String noticePeriod;

    @Column(name = "subject_line", length = 300)
    private String subjectLine;

    @Column(name = "intro_text", columnDefinition = "TEXT")
    private String introText;

    @Column(name = "compensation_snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String compensationSnapshotJson;

    @Column(name = "responsibilities_json", nullable = false, columnDefinition = "TEXT")
    private String responsibilitiesJson;

    @Column(name = "sections_json", nullable = false, columnDefinition = "TEXT")
    private String sectionsJson;

    @Column(name = "rendered_html", columnDefinition = "TEXT")
    private String renderedHtml;

    @Column(name = "custom_styling_json", columnDefinition = "TEXT")
    private String customStylingJson;

    @Column(name = "offer_issue_date")
    private LocalDate offerIssueDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "declined_at")
    private Instant declinedAt;

    @Column(name = "candidate_comments", columnDefinition = "TEXT")
    private String candidateComments;

    @Column(name = "signed_offer_path", length = 500)
    private String signedOfferPath;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted = false;

    @Column(name = "onboarding_completed_at")
    private Instant onboardingCompletedAt;

    @Column(name = "pdf_path", length = 500)
    private String pdfPath;

    @Column(name = "docx_path", length = 500)
    private String docxPath;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "issued_by")
    private Long issuedBy;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() { this.updatedAt = Instant.now(); }

    public String getEffectiveDesignation() {
        if (customDesignation != null && !customDesignation.isBlank()) return customDesignation;
        return designation != null ? designation.getName() : "";
    }

    public Long getId() { return id; }
    public String getOfferNumber() { return offerNumber; }
    public void setOfferNumber(String offerNumber) { this.offerNumber = offerNumber; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public Candidate getCandidate() { return candidate; }
    public void setCandidate(Candidate candidate) { this.candidate = candidate; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Designation getDesignation() { return designation; }
    public void setDesignation(Designation designation) { this.designation = designation; }
    public String getCustomDesignation() { return customDesignation; }
    public void setCustomDesignation(String customDesignation) { this.customDesignation = customDesignation; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public Integer getTemplateVersionUsed() { return templateVersionUsed; }
    public void setTemplateVersionUsed(Integer templateVersionUsed) { this.templateVersionUsed = templateVersionUsed; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAcceptanceStatus() { return acceptanceStatus; }
    public void setAcceptanceStatus(String acceptanceStatus) { this.acceptanceStatus = acceptanceStatus; }
    public int getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(int currentVersion) { this.currentVersion = currentVersion; }
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public String getWorkMode() { return workMode; }
    public void setWorkMode(String workMode) { this.workMode = workMode; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public String getWorkLocation() { return workLocation; }
    public void setWorkLocation(String workLocation) { this.workLocation = workLocation; }
    public String getWorkingDays() { return workingDays; }
    public void setWorkingDays(String workingDays) { this.workingDays = workingDays; }
    public String getWorkingHours() { return workingHours; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }
    public String getReportingManager() { return reportingManager; }
    public void setReportingManager(String reportingManager) { this.reportingManager = reportingManager; }
    public String getReportingAuthority() { return reportingAuthority; }
    public void setReportingAuthority(String reportingAuthority) { this.reportingAuthority = reportingAuthority; }
    public String getProbationPeriod() { return probationPeriod; }
    public void setProbationPeriod(String probationPeriod) { this.probationPeriod = probationPeriod; }
    public String getContractDuration() { return contractDuration; }
    public void setContractDuration(String contractDuration) { this.contractDuration = contractDuration; }
    public String getNoticePeriod() { return noticePeriod; }
    public void setNoticePeriod(String noticePeriod) { this.noticePeriod = noticePeriod; }
    public String getSubjectLine() { return subjectLine; }
    public void setSubjectLine(String subjectLine) { this.subjectLine = subjectLine; }
    public String getIntroText() { return introText; }
    public void setIntroText(String introText) { this.introText = introText; }
    public String getCompensationSnapshotJson() { return compensationSnapshotJson; }
    public void setCompensationSnapshotJson(String compensationSnapshotJson) { this.compensationSnapshotJson = compensationSnapshotJson; }
    public String getResponsibilitiesJson() { return responsibilitiesJson; }
    public void setResponsibilitiesJson(String responsibilitiesJson) { this.responsibilitiesJson = responsibilitiesJson; }
    public String getSectionsJson() { return sectionsJson; }
    public void setSectionsJson(String sectionsJson) { this.sectionsJson = sectionsJson; }
    public String getRenderedHtml() { return renderedHtml; }
    public void setRenderedHtml(String renderedHtml) { this.renderedHtml = renderedHtml; }
    public String getCustomStylingJson() { return customStylingJson; }
    public void setCustomStylingJson(String customStylingJson) { this.customStylingJson = customStylingJson; }
    public LocalDate getOfferIssueDate() { return offerIssueDate; }
    public void setOfferIssueDate(LocalDate offerIssueDate) { this.offerIssueDate = offerIssueDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
    public Instant getDeclinedAt() { return declinedAt; }
    public void setDeclinedAt(Instant declinedAt) { this.declinedAt = declinedAt; }
    public String getCandidateComments() { return candidateComments; }
    public void setCandidateComments(String candidateComments) { this.candidateComments = candidateComments; }
    public String getSignedOfferPath() { return signedOfferPath; }
    public void setSignedOfferPath(String signedOfferPath) { this.signedOfferPath = signedOfferPath; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public void setOnboardingCompleted(boolean onboardingCompleted) { this.onboardingCompleted = onboardingCompleted; }
    public Instant getOnboardingCompletedAt() { return onboardingCompletedAt; }
    public void setOnboardingCompletedAt(Instant onboardingCompletedAt) { this.onboardingCompletedAt = onboardingCompletedAt; }
    public String getPdfPath() { return pdfPath; }
    public void setPdfPath(String pdfPath) { this.pdfPath = pdfPath; }
    public String getDocxPath() { return docxPath; }
    public void setDocxPath(String docxPath) { this.docxPath = docxPath; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Long getIssuedBy() { return issuedBy; }
    public void setIssuedBy(Long issuedBy) { this.issuedBy = issuedBy; }
    public Instant getIssuedAt() { return issuedAt; }
    public void setIssuedAt(Instant issuedAt) { this.issuedAt = issuedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
