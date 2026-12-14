package com.nexacraft.hr.template;

import com.nexacraft.hr.compensation.CompensationStructure;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.Designation;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "offer_letter_templates")
public class OfferLetterTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @Column(name = "employment_type", length = 80)
    private String employmentType;

    @Column(name = "header_title", nullable = false, length = 255)
    private String headerTitle;

    @Column(name = "subject_template", nullable = false, length = 300)
    private String subjectTemplate;

    @Column(name = "intro_text", columnDefinition = "TEXT")
    private String introText;

    @Column(name = "footer_text", columnDefinition = "TEXT")
    private String footerText;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "default_compensation_id")
    private CompensationStructure defaultCompensation;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private boolean archived = false;

    @Column(name = "created_by")
    private Long createdBy;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("sortOrder ASC")
    private List<OfferLetterSection> sections = new ArrayList<>();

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
    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }
    public String getHeaderTitle() { return headerTitle; }
    public void setHeaderTitle(String headerTitle) { this.headerTitle = headerTitle; }
    public String getSubjectTemplate() { return subjectTemplate; }
    public void setSubjectTemplate(String subjectTemplate) { this.subjectTemplate = subjectTemplate; }
    public String getIntroText() { return introText; }
    public void setIntroText(String introText) { this.introText = introText; }
    public String getFooterText() { return footerText; }
    public void setFooterText(String footerText) { this.footerText = footerText; }
    public CompensationStructure getDefaultCompensation() { return defaultCompensation; }
    public void setDefaultCompensation(CompensationStructure defaultCompensation) { this.defaultCompensation = defaultCompensation; }
    public int getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(int currentVersion) { this.currentVersion = currentVersion; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public List<OfferLetterSection> getSections() { return sections; }
    public void setSections(List<OfferLetterSection> sections) { this.sections = sections; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
