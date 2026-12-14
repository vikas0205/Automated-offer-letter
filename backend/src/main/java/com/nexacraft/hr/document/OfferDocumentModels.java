package com.nexacraft.hr.document;

import java.math.BigDecimal;
import java.util.List;

public final class OfferDocumentModels {
    private OfferDocumentModels() {}

    public record SlabSnapshot(
            int slabOrder,
            int minUnits,
            Integer maxUnits,
            BigDecimal ratePerUnit,
            BigDecimal fixedBonus,
            String label
    ) {}

    public record CompensationSnapshot(
            Long structureId,
            String structureName,
            String compensationType,
            String currency,
            BigDecimal monthlySalary,
            BigDecimal annualCtc,
            BigDecimal monthlyStipend,
            BigDecimal hourlyRate,
            String salaryRange,
            BigDecimal commissionPercentage,
            String incentiveDetails,
            String conversionCalculationMethod,
            String paymentFrequency,
            String eligibilityRules,
            String verificationCriteria,
            String exclusions,
            String paymentConditions,
            List<SlabSnapshot> slabs
    ) {}

    public record ResponsibilityItem(
            String title,
            String description
    ) {}

    public record SectionItem(
            String sectionKey,
            String sectionTitle,
            String content,
            int sortOrder,
            boolean enabled,
            boolean pageBreakBefore
    ) {}

    public record StylingConfig(
            String headerTitle,
            String footerText,
            String fontSize,
            String paragraphSpacing,
            Boolean showLogo,
            Boolean showSignature,
            Boolean showSeal,
            String hrContactsText
    ) {}
}
