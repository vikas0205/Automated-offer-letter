package com.nexacraft.hr.compensation;

import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.Designation;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "compensation_structures")
public class CompensationStructure {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String code;

    @Column(nullable = false, length = 180)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @Column(name = "compensation_type", nullable = false, length = 60)
    private String compensationType;

    @Column(nullable = false, length = 16)
    private String currency = "INR";

    @Column(name = "monthly_salary", precision = 14, scale = 2)
    private BigDecimal monthlySalary;

    @Column(name = "annual_ctc", precision = 14, scale = 2)
    private BigDecimal annualCtc;

    @Column(name = "monthly_stipend", precision = 14, scale = 2)
    private BigDecimal monthlyStipend;

    @Column(name = "hourly_rate", precision = 14, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "commission_percentage", precision = 6, scale = 2)
    private BigDecimal commissionPercentage;

    @Column(name = "incentive_details", columnDefinition = "TEXT")
    private String incentiveDetails;

    @Column(name = "conversion_calculation_method", length = 60)
    private String conversionCalculationMethod;

    @Column(name = "payment_frequency", length = 60)
    private String paymentFrequency = "MONTHLY";

    @Column(name = "eligibility_rules", columnDefinition = "TEXT")
    private String eligibilityRules;

    @Column(name = "verification_criteria", columnDefinition = "TEXT")
    private String verificationCriteria;

    @Column(columnDefinition = "TEXT")
    private String exclusions;

    @Column(name = "payment_conditions", columnDefinition = "TEXT")
    private String paymentConditions;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "structure", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("slabOrder ASC")
    private List<CompensationSlab> slabs = new ArrayList<>();

    @OneToMany(mappedBy = "structure", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<CompensationRule> rules = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Designation getDesignation() { return designation; }
    public void setDesignation(Designation designation) { this.designation = designation; }
    public String getCompensationType() { return compensationType; }
    public void setCompensationType(String compensationType) { this.compensationType = compensationType; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getMonthlySalary() { return monthlySalary; }
    public void setMonthlySalary(BigDecimal monthlySalary) { this.monthlySalary = monthlySalary; }
    public BigDecimal getAnnualCtc() { return annualCtc; }
    public void setAnnualCtc(BigDecimal annualCtc) { this.annualCtc = annualCtc; }
    public BigDecimal getMonthlyStipend() { return monthlyStipend; }
    public void setMonthlyStipend(BigDecimal monthlyStipend) { this.monthlyStipend = monthlyStipend; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public BigDecimal getCommissionPercentage() { return commissionPercentage; }
    public void setCommissionPercentage(BigDecimal commissionPercentage) { this.commissionPercentage = commissionPercentage; }
    public String getIncentiveDetails() { return incentiveDetails; }
    public void setIncentiveDetails(String incentiveDetails) { this.incentiveDetails = incentiveDetails; }
    public String getConversionCalculationMethod() { return conversionCalculationMethod; }
    public void setConversionCalculationMethod(String conversionCalculationMethod) { this.conversionCalculationMethod = conversionCalculationMethod; }
    public String getPaymentFrequency() { return paymentFrequency; }
    public void setPaymentFrequency(String paymentFrequency) { this.paymentFrequency = paymentFrequency; }
    public String getEligibilityRules() { return eligibilityRules; }
    public void setEligibilityRules(String eligibilityRules) { this.eligibilityRules = eligibilityRules; }
    public String getVerificationCriteria() { return verificationCriteria; }
    public void setVerificationCriteria(String verificationCriteria) { this.verificationCriteria = verificationCriteria; }
    public String getExclusions() { return exclusions; }
    public void setExclusions(String exclusions) { this.exclusions = exclusions; }
    public String getPaymentConditions() { return paymentConditions; }
    public void setPaymentConditions(String paymentConditions) { this.paymentConditions = paymentConditions; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<CompensationSlab> getSlabs() { return slabs; }
    public void setSlabs(List<CompensationSlab> slabs) { this.slabs = slabs; }
    public List<CompensationRule> getRules() { return rules; }
    public void setRules(List<CompensationRule> rules) { this.rules = rules; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
