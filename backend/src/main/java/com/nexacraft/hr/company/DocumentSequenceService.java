package com.nexacraft.hr.company;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

@Service
public class DocumentSequenceService {
    private final DocumentSequenceRepository sequenceRepository;
    private final CompanySettingsRepository companySettingsRepository;

    public DocumentSequenceService(
            DocumentSequenceRepository sequenceRepository,
            CompanySettingsRepository companySettingsRepository
    ) {
        this.sequenceRepository = sequenceRepository;
        this.companySettingsRepository = companySettingsRepository;
    }

    @Transactional
    public String nextCandidateCode() {
        CompanySettings settings = getSettings();
        long next = increment("CANDIDATE", settings.getCandidatePrefix(), 0);
        return String.format("%s%03d", settings.getCandidatePrefix(), next);
    }

    @Transactional
    public String nextEmployeeCode() {
        CompanySettings settings = getSettings();
        int year = Year.now().getValue();
        String prefix = (settings.getEmployeePrefix() != null && !settings.getEmployeePrefix().isBlank())
                ? settings.getEmployeePrefix().trim() : "NC-OFF";
        long next = increment("EMPLOYEE", prefix, year);
        return String.format("%s-%d-%04d", prefix, year, next);
    }

    @Transactional
    public String nextOfferNumber(String departmentCode) {
        CompanySettings settings = getSettings();
        int year = Year.now().getValue();
        String key;
        String prefix;
        switch (departmentCode) {
            case "TECHNICAL" -> {
                key = "OFFER_TECHNICAL";
                prefix = settings.getTechOfferPrefix();
            }
            case "FREELANCE_HR" -> {
                key = "OFFER_FREELANCE_HR";
                prefix = settings.getHrOfferPrefix();
            }
            case "TELECALLER" -> {
                key = "OFFER_TELECALLER";
                prefix = settings.getTelecallerOfferPrefix();
            }
            default -> {
                key = "OFFER_" + departmentCode;
                prefix = "NC-" + departmentCode.substring(0, Math.min(4, departmentCode.length()));
            }
        }
        long next = increment(key, prefix, year);
        return String.format("%s-%d-%04d", prefix, year, next);
    }

    private long increment(String key, String prefix, int year) {
        DocumentSequence seq = sequenceRepository.findForUpdate(key, year)
                .orElseGet(() -> {
                    DocumentSequence created = new DocumentSequence();
                    created.setSequenceKey(key);
                    created.setPrefix(prefix);
                    created.setSequenceYear(year);
                    created.setCurrentValue(0L);
                    return sequenceRepository.saveAndFlush(created);
                });
        seq.setPrefix(prefix);
        seq.setCurrentValue(seq.getCurrentValue() + 1);
        sequenceRepository.save(seq);
        return seq.getCurrentValue();
    }

    private CompanySettings getSettings() {
        return companySettingsRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Company settings not initialized"));
    }
}
