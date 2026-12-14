package com.nexacraft.hr.company;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "company_settings")
public class CompanySettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_name", nullable = false, length = 200)
    private String companyName = "NexaCraft Private Limited";

    @Column(name = "logo_path", length = 500)
    private String logoPath;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(name = "official_email", nullable = false, length = 180)
    private String officialEmail = "nexacraft.hr@gmail.com";

    @Column(name = "contact_number", length = 50)
    private String contactNumber;

    @Column(length = 255)
    private String website;

    @Column(name = "letterhead_title", length = 255)
    private String letterheadTitle;

    @Column(name = "letterhead_subtitle", length = 255)
    private String letterheadSubtitle;

    @Column(name = "authorized_signatory_name", length = 150)
    private String authorizedSignatoryName;

    @Column(name = "authorized_signatory_designation", length = 150)
    private String authorizedSignatoryDesignation;

    @Column(name = "signature_image_path", length = 500)
    private String signatureImagePath;

    @Column(name = "company_seal_path", length = 500)
    private String companySealPath;

    @Column(name = "document_footer", columnDefinition = "TEXT")
    private String documentFooter;

    @Column(name = "tech_offer_prefix", nullable = false, length = 30)
    private String techOfferPrefix = "NC-TECH";

    @Column(name = "hr_offer_prefix", nullable = false, length = 30)
    private String hrOfferPrefix = "NC-HR";

    @Column(name = "telecaller_offer_prefix", nullable = false, length = 30)
    private String telecallerOfferPrefix = "NC-TEL";

    @Column(name = "candidate_prefix", nullable = false, length = 30)
    private String candidatePrefix = "NEX";

    @Column(name = "employee_prefix", nullable = false, length = 30)
    private String employeePrefix = "NEX-EMP";

    @Column(name = "smtp_enabled", nullable = false)
    private boolean smtpEnabled = false;

    @Column(name = "smtp_host", length = 200)
    private String smtpHost;

    @Column(name = "smtp_port")
    private Integer smtpPort = 587;

    @Column(name = "smtp_username", length = 200)
    private String smtpUsername;

    @Column(name = "smtp_sender_name", length = 150)
    private String smtpSenderName;

    @Column(name = "smtp_sender_address", length = 180)
    private String smtpSenderAddress;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getLogoPath() { return logoPath; }
    public void setLogoPath(String logoPath) { this.logoPath = logoPath; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getOfficialEmail() { return officialEmail; }
    public void setOfficialEmail(String officialEmail) { this.officialEmail = officialEmail; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getLetterheadTitle() { return letterheadTitle; }
    public void setLetterheadTitle(String letterheadTitle) { this.letterheadTitle = letterheadTitle; }
    public String getLetterheadSubtitle() { return letterheadSubtitle; }
    public void setLetterheadSubtitle(String letterheadSubtitle) { this.letterheadSubtitle = letterheadSubtitle; }
    public String getAuthorizedSignatoryName() { return authorizedSignatoryName; }
    public void setAuthorizedSignatoryName(String authorizedSignatoryName) { this.authorizedSignatoryName = authorizedSignatoryName; }
    public String getAuthorizedSignatoryDesignation() { return authorizedSignatoryDesignation; }
    public void setAuthorizedSignatoryDesignation(String authorizedSignatoryDesignation) { this.authorizedSignatoryDesignation = authorizedSignatoryDesignation; }
    public String getSignatureImagePath() { return signatureImagePath; }
    public void setSignatureImagePath(String signatureImagePath) { this.signatureImagePath = signatureImagePath; }
    public String getCompanySealPath() { return companySealPath; }
    public void setCompanySealPath(String companySealPath) { this.companySealPath = companySealPath; }
    public String getDocumentFooter() { return documentFooter; }
    public void setDocumentFooter(String documentFooter) { this.documentFooter = documentFooter; }
    public String getTechOfferPrefix() { return techOfferPrefix; }
    public void setTechOfferPrefix(String techOfferPrefix) { this.techOfferPrefix = techOfferPrefix; }
    public String getHrOfferPrefix() { return hrOfferPrefix; }
    public void setHrOfferPrefix(String hrOfferPrefix) { this.hrOfferPrefix = hrOfferPrefix; }
    public String getTelecallerOfferPrefix() { return telecallerOfferPrefix; }
    public void setTelecallerOfferPrefix(String telecallerOfferPrefix) { this.telecallerOfferPrefix = telecallerOfferPrefix; }
    public String getCandidatePrefix() { return candidatePrefix; }
    public void setCandidatePrefix(String candidatePrefix) { this.candidatePrefix = candidatePrefix; }
    public String getEmployeePrefix() { return employeePrefix; }
    public void setEmployeePrefix(String employeePrefix) { this.employeePrefix = employeePrefix; }
    public boolean isSmtpEnabled() { return smtpEnabled; }
    public void setSmtpEnabled(boolean smtpEnabled) { this.smtpEnabled = smtpEnabled; }
    public String getSmtpHost() { return smtpHost; }
    public void setSmtpHost(String smtpHost) { this.smtpHost = smtpHost; }
    public Integer getSmtpPort() { return smtpPort; }
    public void setSmtpPort(Integer smtpPort) { this.smtpPort = smtpPort; }
    public String getSmtpUsername() { return smtpUsername; }
    public void setSmtpUsername(String smtpUsername) { this.smtpUsername = smtpUsername; }
    public String getSmtpSenderName() { return smtpSenderName; }
    public void setSmtpSenderName(String smtpSenderName) { this.smtpSenderName = smtpSenderName; }
    public String getSmtpSenderAddress() { return smtpSenderAddress; }
    public void setSmtpSenderAddress(String smtpSenderAddress) { this.smtpSenderAddress = smtpSenderAddress; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
