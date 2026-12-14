package com.nexacraft.hr.compensation;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class CompensationService {
    private final CompensationStructureRepository repository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AuditService auditService;

    public CompensationService(
            CompensationStructureRepository repository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            AuditService auditService
    ) {
        this.repository = repository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.auditService = auditService;
    }

    public record SlabInput(
            int slabOrder,
            int minUnits,
            Integer maxUnits,
            @NotNull BigDecimal ratePerUnit,
            BigDecimal fixedBonus,
            String label
    ) {}

    public record RuleInput(
            @NotBlank String ruleName,
            @NotBlank String ruleType,
            String ruleExpression,
            String description,
            boolean enabled
    ) {}

    public record CompensationRequest(
            String code,
            @NotBlank String name,
            @NotNull Long departmentId,
            Long designationId,
            @NotBlank String compensationType,
            String currency,
            BigDecimal monthlySalary,
            BigDecimal annualCtc,
            BigDecimal monthlyStipend,
            BigDecimal hourlyRate,
            BigDecimal commissionPercentage,
            String incentiveDetails,
            String conversionCalculationMethod,
            String paymentFrequency,
            String eligibilityRules,
            String verificationCriteria,
            String exclusions,
            String paymentConditions,
            Boolean active,
            List<SlabInput> slabs,
            List<RuleInput> rules
    ) {}

    public record CalculateRequest(
            Long structureId,
            String compensationType,
            BigDecimal monthlySalary,
            BigDecimal annualCtc,
            BigDecimal monthlyStipend,
            BigDecimal hourlyRate,
            BigDecimal hoursWorked,
            BigDecimal commissionPercentage,
            BigDecimal eligibleTeamSales,
            Integer verifiedConversions,
            String conversionCalculationMethod,
            List<SlabInput> customSlabs
    ) {}

    public record CalculationBreakdownLine(String label, BigDecimal amount, String note) {}

    public record CalculationResult(
            String compensationType,
            String calculationMethod,
            BigDecimal totalPayout,
            BigDecimal annualizedEstimate,
            List<CalculationBreakdownLine> breakdown,
            String summaryText
    ) {}

    public List<CompensationStructure> list(Long departmentId) {
        if (departmentId != null) {
            return repository.findByDepartmentIdAndActiveTrueOrderByIdAsc(departmentId);
        }
        return repository.findAllByOrderByDepartmentIdAscIdAsc();
    }

    public CompensationStructure get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Compensation structure not found"));
    }

    @Transactional
    public CompensationStructure create(CompensationRequest req) {
        validateCompensation(req);
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        Designation des = req.designationId() != null
                ? designationRepository.findById(req.designationId())
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found"))
                : null;

        CompensationStructure cs = new CompensationStructure();
        String code = (req.code() != null && !req.code().isBlank())
                ? req.code().trim().toUpperCase()
                : "COMP_" + dept.getCode() + "_" + System.currentTimeMillis();
        cs.setCode(code);
        applyRequest(cs, req, dept, des);
        cs = repository.save(cs);
        auditService.log("COMPENSATION_CREATED", "COMPENSATION", cs.getId(), "Created compensation structure " + cs.getName(), null);
        return cs;
    }

    @Transactional
    public CompensationStructure update(Long id, CompensationRequest req) {
        validateCompensation(req);
        CompensationStructure cs = get(id);
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        Designation des = req.designationId() != null
                ? designationRepository.findById(req.designationId())
                    .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found"))
                : null;
        applyRequest(cs, req, dept, des);
        cs = repository.save(cs);
        auditService.log("COMPENSATION_UPDATED", "COMPENSATION", cs.getId(), "Updated compensation structure " + cs.getName(), null);
        return cs;
    }

    @Transactional
    public CompensationStructure replaceSlabs(Long structureId, List<SlabInput> slabs) {
        CompensationStructure cs = get(structureId);
        validateSlabs(slabs);
        cs.getSlabs().clear();
        for (SlabInput in : slabs) {
            CompensationSlab s = new CompensationSlab();
            s.setStructure(cs);
            s.setSlabOrder(in.slabOrder());
            s.setMinUnits(in.minUnits());
            s.setMaxUnits(in.maxUnits());
            s.setRatePerUnit(in.ratePerUnit());
            s.setFixedBonus(in.fixedBonus() != null ? in.fixedBonus() : BigDecimal.ZERO);
            s.setLabel(in.label());
            cs.getSlabs().add(s);
        }
        cs = repository.save(cs);
        auditService.log("COMPENSATION_SLABS_UPDATED", "COMPENSATION", cs.getId(), "Updated slabs for " + cs.getName(), null);
        return cs;
    }

    public CalculationResult calculate(CalculateRequest req) {
        CompensationStructure loaded = req.structureId() != null ? get(req.structureId()) : null;
        String type = req.compensationType() != null ? req.compensationType()
                : (loaded != null ? loaded.getCompensationType() : "FIXED_MONTHLY");

        List<CalculationBreakdownLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal annual = BigDecimal.ZERO;
        String method = req.conversionCalculationMethod() != null ? req.conversionCalculationMethod()
                : (loaded != null && loaded.getConversionCalculationMethod() != null
                    ? loaded.getConversionCalculationMethod() : "FINAL_SLAB_RATE_ALL");
        String summary;

        switch (type) {
            case "FIXED_MONTHLY", "ANNUAL_CTC", "FIXED_PLUS_INCENTIVES" -> {
                BigDecimal monthly = req.monthlySalary() != null ? req.monthlySalary()
                        : (loaded != null ? loaded.getMonthlySalary() : null);
                BigDecimal ctc = req.annualCtc() != null ? req.annualCtc()
                        : (loaded != null ? loaded.getAnnualCtc() : null);
                if (monthly == null && ctc != null) {
                    monthly = ctc.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
                } else if (monthly != null && ctc == null) {
                    ctc = monthly.multiply(BigDecimal.valueOf(12));
                }
                monthly = nz(monthly);
                ctc = nz(ctc);
                total = monthly;
                annual = ctc;
                lines.add(new CalculationBreakdownLine("Monthly Fixed Salary", monthly, "Base monthly remuneration"));
                lines.add(new CalculationBreakdownLine("Annualized CTC", ctc, "12-month annualized package"));
                summary = String.format("Monthly Salary: INR %s | Annual CTC: INR %s", monthly.toPlainString(), ctc.toPlainString());
            }
            case "MONTHLY_STIPEND" -> {
                BigDecimal stipend = nz(req.monthlyStipend() != null ? req.monthlyStipend()
                        : (loaded != null ? loaded.getMonthlyStipend() : BigDecimal.ZERO));
                total = stipend;
                annual = stipend.multiply(BigDecimal.valueOf(12));
                lines.add(new CalculationBreakdownLine("Monthly Stipend", stipend, "Internship / Trainee monthly stipend"));
                summary = String.format("Monthly Stipend: INR %s", stipend.toPlainString());
            }
            case "HOURLY" -> {
                BigDecimal rate = nz(req.hourlyRate() != null ? req.hourlyRate()
                        : (loaded != null ? loaded.getHourlyRate() : BigDecimal.ZERO));
                BigDecimal hrs = nz(req.hoursWorked() != null ? req.hoursWorked() : BigDecimal.valueOf(160));
                total = rate.multiply(hrs).setScale(2, RoundingMode.HALF_UP);
                annual = total.multiply(BigDecimal.valueOf(12));
                lines.add(new CalculationBreakdownLine("Hourly Compensation", total, hrs + " hrs x INR " + rate + "/hr"));
                summary = String.format("Hourly Rate: INR %s/hr | Estimated (%s hrs): INR %s", rate, hrs, total);
            }
            case "COMMISSION_BASED" -> {
                BigDecimal pct = nz(req.commissionPercentage() != null ? req.commissionPercentage()
                        : (loaded != null ? loaded.getCommissionPercentage() : BigDecimal.valueOf(12)));
                BigDecimal sales = nz(req.eligibleTeamSales() != null ? req.eligibleTeamSales() : BigDecimal.ZERO);
                total = sales.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                annual = total.multiply(BigDecimal.valueOf(12));
                lines.add(new CalculationBreakdownLine("Eligible Verified Team Sales", sales, "Net realized sales excluding refunds/cancellations/fraud"));
                lines.add(new CalculationBreakdownLine("Commission (" + pct + "%)", total, "Eligible Total Team Sales x " + pct + "%"));
                summary = String.format("Commission: %s%% of Eligible Verified Team Sales (Sample Sales INR %s => Commission INR %s)", pct, sales, total);
            }
            case "CONVERSION_BASED", "PERFORMANCE_BASED" -> {
                int units = req.verifiedConversions() != null ? Math.max(0, req.verifiedConversions()) : 0;
                List<SlabInput> slabs = resolveSlabs(req.customSlabs(), loaded);
                if (slabs.isEmpty()) {
                    throw new Exceptions.BadRequestException("Conversion slabs are required for conversion-based calculation");
                }
                if ("PROGRESSIVE_SLAB".equalsIgnoreCase(method)) {
                    for (SlabInput s : slabs) {
                        if (units < s.minUnits()) continue;
                        int upper = s.maxUnits() != null ? Math.min(units, s.maxUnits()) : units;
                        int countInSlab = Math.max(0, upper - s.minUnits() + 1);
                        if (countInSlab > 0) {
                            BigDecimal sub = s.ratePerUnit().multiply(BigDecimal.valueOf(countInSlab)).add(nz(s.fixedBonus()));
                            total = total.add(sub);
                            lines.add(new CalculationBreakdownLine(
                                    s.label() != null ? s.label() : (s.minUnits() + "-" + (s.maxUnits() != null ? s.maxUnits() : "+")),
                                    sub,
                                    countInSlab + " conversions x INR " + s.ratePerUnit()
                            ));
                        }
                    }
                    summary = String.format("Progressive Slab-Wise Calculation: %d verified conversions => INR %s", units, total);
                } else {
                    method = "FINAL_SLAB_RATE_ALL";
                    SlabInput matched = null;
                    for (SlabInput s : slabs) {
                        if (units >= s.minUnits() && (s.maxUnits() == null || units <= s.maxUnits())) {
                            matched = s;
                            break;
                        }
                    }
                    if (units > 0 && matched == null) {
                        matched = slabs.get(slabs.size() - 1);
                    }
                    if (matched != null && units > 0) {
                        total = matched.ratePerUnit().multiply(BigDecimal.valueOf(units)).add(nz(matched.fixedBonus()));
                        lines.add(new CalculationBreakdownLine(
                                "Final Slab (" + (matched.label() != null ? matched.label() : matched.minUnits() + "+") + ")",
                                total,
                                units + " conversions x INR " + matched.ratePerUnit() + " (Final slab rate applied to all eligible conversions)"
                        ));
                    } else {
                        lines.add(new CalculationBreakdownLine("0 Conversions", BigDecimal.ZERO, "No eligible verified conversions"));
                    }
                    summary = String.format("Final Slab Rate Applied to All Eligible Conversions: %d conversions => INR %s", units, total);
                }
                annual = total.multiply(BigDecimal.valueOf(12));
            }
            default -> summary = "Custom compensation arrangement as configured in offer terms.";
        }

        return new CalculationResult(type, method, total.setScale(2, RoundingMode.HALF_UP),
                annual.setScale(2, RoundingMode.HALF_UP), lines, summary);
    }

    private List<SlabInput> resolveSlabs(List<SlabInput> customSlabs, CompensationStructure loaded) {
        if (customSlabs != null && !customSlabs.isEmpty()) {
            return customSlabs.stream().sorted(Comparator.comparingInt(SlabInput::minUnits)).toList();
        }
        if (loaded != null && loaded.getSlabs() != null) {
            return loaded.getSlabs().stream()
                    .sorted(Comparator.comparingInt(CompensationSlab::getMinUnits))
                    .map(s -> new SlabInput(s.getSlabOrder(), s.getMinUnits(), s.getMaxUnits(), s.getRatePerUnit(), s.getFixedBonus(), s.getLabel()))
                    .toList();
        }
        return List.of();
    }

    private void applyRequest(CompensationStructure cs, CompensationRequest req, Department dept, Designation des) {
        cs.setName(req.name().trim());
        cs.setDepartment(dept);
        cs.setDesignation(des);
        cs.setCompensationType(req.compensationType());
        cs.setCurrency(req.currency() != null && !req.currency().isBlank() ? req.currency().trim() : "INR");
        cs.setMonthlySalary(req.monthlySalary());
        cs.setAnnualCtc(req.annualCtc());
        cs.setMonthlyStipend(req.monthlyStipend());
        cs.setHourlyRate(req.hourlyRate());
        cs.setCommissionPercentage(req.commissionPercentage());
        cs.setIncentiveDetails(req.incentiveDetails());
        cs.setConversionCalculationMethod(req.conversionCalculationMethod());
        cs.setPaymentFrequency(req.paymentFrequency() != null ? req.paymentFrequency() : "MONTHLY");
        cs.setEligibilityRules(req.eligibilityRules());
        cs.setVerificationCriteria(req.verificationCriteria());
        cs.setExclusions(req.exclusions());
        cs.setPaymentConditions(req.paymentConditions());
        if (req.active() != null) cs.setActive(req.active());

        if (req.slabs() != null) {
            validateSlabs(req.slabs());
            cs.getSlabs().clear();
            for (SlabInput in : req.slabs()) {
                CompensationSlab s = new CompensationSlab();
                s.setStructure(cs);
                s.setSlabOrder(in.slabOrder());
                s.setMinUnits(in.minUnits());
                s.setMaxUnits(in.maxUnits());
                s.setRatePerUnit(in.ratePerUnit());
                s.setFixedBonus(in.fixedBonus() != null ? in.fixedBonus() : BigDecimal.ZERO);
                s.setLabel(in.label());
                cs.getSlabs().add(s);
            }
        }
        if (req.rules() != null) {
            cs.getRules().clear();
            for (RuleInput rIn : req.rules()) {
                CompensationRule r = new CompensationRule();
                r.setStructure(cs);
                r.setRuleName(rIn.ruleName());
                r.setRuleType(rIn.ruleType());
                r.setRuleExpression(rIn.ruleExpression());
                r.setDescription(rIn.description());
                r.setEnabled(rIn.enabled());
                cs.getRules().add(r);
            }
        }
    }

    private void validateCompensation(CompensationRequest req) {
        if (req.commissionPercentage() != null && (req.commissionPercentage().compareTo(BigDecimal.ZERO) < 0
                || req.commissionPercentage().compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new Exceptions.BadRequestException("Commission percentage must be between 0 and 100");
        }
        if (req.monthlySalary() != null && req.monthlySalary().compareTo(BigDecimal.ZERO) < 0) {
            throw new Exceptions.BadRequestException("Monthly salary cannot be negative");
        }
        if (req.annualCtc() != null && req.annualCtc().compareTo(BigDecimal.ZERO) < 0) {
            throw new Exceptions.BadRequestException("Annual CTC cannot be negative");
        }
        if (req.monthlyStipend() != null && req.monthlyStipend().compareTo(BigDecimal.ZERO) < 0) {
            throw new Exceptions.BadRequestException("Monthly stipend cannot be negative");
        }
    }

    private void validateSlabs(List<SlabInput> slabs) {
        if (slabs == null) return;
        for (SlabInput s : slabs) {
            if (s.minUnits() < 0) throw new Exceptions.BadRequestException("Slab min units cannot be negative");
            if (s.maxUnits() != null && s.maxUnits() < s.minUnits()) {
                throw new Exceptions.BadRequestException("Slab max units must be >= min units");
            }
            if (s.ratePerUnit() == null || s.ratePerUnit().compareTo(BigDecimal.ZERO) < 0) {
                throw new Exceptions.BadRequestException("Slab rate per unit must be >= 0");
            }
        }
    }

    private BigDecimal nz(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }
}
