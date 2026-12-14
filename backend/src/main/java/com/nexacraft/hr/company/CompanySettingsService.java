package com.nexacraft.hr.company;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CompanySettingsService {
    private final CompanySettingsRepository repository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public CompanySettingsService(
            CompanySettingsRepository repository,
            FileStorageService fileStorageService,
            AuditService auditService
    ) {
        this.repository = repository;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    public CompanySettings get() {
        return repository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Company settings missing"));
    }

    public record UpdateCompanySettingsRequest(
            String companyName,
            String address,
            String officialEmail,
            String contactNumber,
            String website,
            String letterheadTitle,
            String letterheadSubtitle,
            String authorizedSignatoryName,
            String authorizedSignatoryDesignation,
            String documentFooter,
            String techOfferPrefix,
            String hrOfferPrefix,
            String telecallerOfferPrefix,
            String candidatePrefix,
            String employeePrefix,
            Boolean smtpEnabled,
            String smtpHost,
            Integer smtpPort,
            String smtpUsername,
            String smtpSenderName,
            String smtpSenderAddress
    ) {}

    @Transactional
    public CompanySettings update(UpdateCompanySettingsRequest req, UserPrincipal actor) {
        CompanySettings s = get();
        if (req.companyName() != null && !req.companyName().isBlank()) s.setCompanyName(req.companyName().trim());
        if (req.address() != null) s.setAddress(req.address());
        if (req.officialEmail() != null && !req.officialEmail().isBlank()) s.setOfficialEmail(req.officialEmail().trim());
        if (req.contactNumber() != null) s.setContactNumber(req.contactNumber());
        if (req.website() != null) s.setWebsite(req.website());
        if (req.letterheadTitle() != null) s.setLetterheadTitle(req.letterheadTitle());
        if (req.letterheadSubtitle() != null) s.setLetterheadSubtitle(req.letterheadSubtitle());
        if (req.authorizedSignatoryName() != null) s.setAuthorizedSignatoryName(req.authorizedSignatoryName());
        if (req.authorizedSignatoryDesignation() != null) s.setAuthorizedSignatoryDesignation(req.authorizedSignatoryDesignation());
        if (req.documentFooter() != null) s.setDocumentFooter(req.documentFooter());
        if (req.techOfferPrefix() != null && !req.techOfferPrefix().isBlank()) s.setTechOfferPrefix(req.techOfferPrefix().trim().toUpperCase());
        if (req.hrOfferPrefix() != null && !req.hrOfferPrefix().isBlank()) s.setHrOfferPrefix(req.hrOfferPrefix().trim().toUpperCase());
        if (req.telecallerOfferPrefix() != null && !req.telecallerOfferPrefix().isBlank()) s.setTelecallerOfferPrefix(req.telecallerOfferPrefix().trim().toUpperCase());
        if (req.candidatePrefix() != null && !req.candidatePrefix().isBlank()) s.setCandidatePrefix(req.candidatePrefix().trim().toUpperCase());
        if (req.employeePrefix() != null && !req.employeePrefix().isBlank()) s.setEmployeePrefix(req.employeePrefix().trim().toUpperCase());
        if (req.smtpEnabled() != null) s.setSmtpEnabled(req.smtpEnabled());
        if (req.smtpHost() != null) s.setSmtpHost(req.smtpHost());
        if (req.smtpPort() != null) s.setSmtpPort(req.smtpPort());
        if (req.smtpUsername() != null) s.setSmtpUsername(req.smtpUsername());
        if (req.smtpSenderName() != null) s.setSmtpSenderName(req.smtpSenderName());
        if (req.smtpSenderAddress() != null) s.setSmtpSenderAddress(req.smtpSenderAddress());
        s.setUpdatedBy(actor != null ? actor.getId() : null);

        s = repository.save(s);
        auditService.log("COMPANY_SETTINGS_UPDATED", "COMPANY_SETTINGS", s.getId(), "Updated company settings and branding", null);
        return s;
    }

    @Transactional
    public CompanySettings uploadBrandingAsset(String assetType, MultipartFile file, UserPrincipal actor) {
        String storedPath = fileStorageService.storeUploadedFile(file, "branding", true);
        CompanySettings s = get();
        switch (assetType.toLowerCase()) {
            case "logo" -> s.setLogoPath(storedPath);
            case "signature" -> s.setSignatureImagePath(storedPath);
            case "seal" -> s.setCompanySealPath(storedPath);
            default -> throw new IllegalArgumentException("Invalid asset type: " + assetType);
        }
        s.setUpdatedBy(actor != null ? actor.getId() : null);
        s = repository.save(s);
        auditService.log("COMPANY_ASSET_UPLOADED", "COMPANY_SETTINGS", s.getId(), "Uploaded " + assetType + " branding asset", null);
        return s;
    }
}
