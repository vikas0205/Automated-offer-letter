package com.nexacraft.hr.template;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.Exceptions;
import com.nexacraft.hr.compensation.CompensationStructure;
import com.nexacraft.hr.compensation.CompensationStructureRepository;
import com.nexacraft.hr.department.Department;
import com.nexacraft.hr.department.DepartmentRepository;
import com.nexacraft.hr.department.Designation;
import com.nexacraft.hr.department.DesignationRepository;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class TemplateService {
    private final OfferLetterTemplateRepository templateRepository;
    private final TemplateVersionRepository versionRepository;
    private final JobResponsibilityRepository responsibilityRepository;
    private final TermsClauseRepository termsClauseRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final CompensationStructureRepository compensationRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public TemplateService(
            OfferLetterTemplateRepository templateRepository,
            TemplateVersionRepository versionRepository,
            JobResponsibilityRepository responsibilityRepository,
            TermsClauseRepository termsClauseRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            CompensationStructureRepository compensationRepository,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.templateRepository = templateRepository;
        this.versionRepository = versionRepository;
        this.responsibilityRepository = responsibilityRepository;
        this.termsClauseRepository = termsClauseRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.compensationRepository = compensationRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record SectionInput(
            String sectionKey,
            @NotBlank String sectionTitle,
            @NotBlank String content,
            int sortOrder,
            boolean enabled,
            boolean pageBreakBefore
    ) {}

    public record TemplateRequest(
            String code,
            @NotBlank String name,
            @NotNull Long departmentId,
            Long designationId,
            String employmentType,
            @NotBlank String headerTitle,
            @NotBlank String subjectTemplate,
            String introText,
            String footerText,
            Long defaultCompensationId,
            Boolean active,
            String changeSummary,
            List<SectionInput> sections
    ) {}

    public record ResponsibilityRequest(
            @NotNull Long departmentId,
            Long designationId,
            @NotBlank String title,
            @NotBlank String description,
            int sortOrder,
            boolean isDefault,
            Boolean active
    ) {}

    public record TermsClauseRequest(
            String code,
            @NotBlank String sectionKey,
            @NotBlank String sectionTitle,
            Long departmentId,
            Long designationId,
            @NotBlank String content,
            int sortOrder,
            boolean enabled
    ) {}

    public List<OfferLetterTemplate> listTemplates(Long departmentId, boolean includeArchived) {
        if (departmentId != null) {
            return templateRepository.findByDepartmentIdAndArchivedFalseOrderByIdAsc(departmentId);
        }
        return includeArchived ? templateRepository.findAll() : templateRepository.findByArchivedFalseOrderByDepartmentIdAscIdAsc();
    }

    public OfferLetterTemplate getTemplate(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Template not found"));
    }

    @Transactional
    public OfferLetterTemplate createTemplate(TemplateRequest req, UserPrincipal actor) {
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        Designation des = req.designationId() != null
                ? designationRepository.findById(req.designationId()).orElse(null)
                : null;
        CompensationStructure comp = req.defaultCompensationId() != null
                ? compensationRepository.findById(req.defaultCompensationId()).orElse(null)
                : null;

        OfferLetterTemplate tpl = new OfferLetterTemplate();
        String code = (req.code() != null && !req.code().isBlank())
                ? req.code().trim().toUpperCase()
                : "TPL_" + dept.getCode() + "_" + System.currentTimeMillis();
        tpl.setCode(code);
        applyTemplate(tpl, req, dept, des, comp);
        tpl.setCurrentVersion(1);
        tpl.setCreatedBy(actor != null ? actor.getId() : null);
        tpl = templateRepository.save(tpl);
        saveTemplateVersion(tpl, "Initial template version", actor);
        auditService.log("TEMPLATE_CREATED", "TEMPLATE", tpl.getId(), "Created template " + tpl.getName(), null);
        return tpl;
    }

    @Transactional
    public OfferLetterTemplate updateTemplate(Long id, TemplateRequest req, UserPrincipal actor) {
        OfferLetterTemplate tpl = getTemplate(id);
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        Designation des = req.designationId() != null
                ? designationRepository.findById(req.designationId()).orElse(null)
                : null;
        CompensationStructure comp = req.defaultCompensationId() != null
                ? compensationRepository.findById(req.defaultCompensationId()).orElse(null)
                : null;

        applyTemplate(tpl, req, dept, des, comp);
        tpl.setCurrentVersion(tpl.getCurrentVersion() + 1);
        tpl = templateRepository.save(tpl);
        saveTemplateVersion(tpl, req.changeSummary() != null ? req.changeSummary() : "Template updated", actor);
        auditService.log("TEMPLATE_UPDATED", "TEMPLATE", tpl.getId(),
                "Updated template " + tpl.getName() + " to v" + tpl.getCurrentVersion(), null);
        return tpl;
    }

    @Transactional
    public OfferLetterTemplate updateSections(Long templateId, List<SectionInput> sections, UserPrincipal actor) {
        OfferLetterTemplate tpl = getTemplate(templateId);
        replaceSections(tpl, sections);
        tpl.setCurrentVersion(tpl.getCurrentVersion() + 1);
        tpl = templateRepository.save(tpl);
        saveTemplateVersion(tpl, "Updated document sections", actor);
        auditService.log("TEMPLATE_SECTIONS_UPDATED", "TEMPLATE", tpl.getId(),
                "Updated sections for " + tpl.getName() + " (v" + tpl.getCurrentVersion() + ")", null);
        return tpl;
    }

    @Transactional
    public OfferLetterTemplate duplicateTemplate(Long id, UserPrincipal actor) {
        OfferLetterTemplate src = getTemplate(id);
        OfferLetterTemplate copy = new OfferLetterTemplate();
        copy.setCode(src.getCode() + "_COPY_" + System.currentTimeMillis() % 10000);
        copy.setName(src.getName() + " (Copy)");
        copy.setDepartment(src.getDepartment());
        copy.setDesignation(src.getDesignation());
        copy.setEmploymentType(src.getEmploymentType());
        copy.setHeaderTitle(src.getHeaderTitle());
        copy.setSubjectTemplate(src.getSubjectTemplate());
        copy.setIntroText(src.getIntroText());
        copy.setFooterText(src.getFooterText());
        copy.setDefaultCompensation(src.getDefaultCompensation());
        copy.setCurrentVersion(1);
        copy.setActive(true);
        copy.setArchived(false);
        copy.setCreatedBy(actor != null ? actor.getId() : null);
        for (OfferLetterSection s : src.getSections()) {
            OfferLetterSection sec = new OfferLetterSection();
            sec.setTemplate(copy);
            sec.setSectionKey(s.getSectionKey());
            sec.setSectionTitle(s.getSectionTitle());
            sec.setContent(s.getContent());
            sec.setSortOrder(s.getSortOrder());
            sec.setEnabled(s.isEnabled());
            sec.setPageBreakBefore(s.isPageBreakBefore());
            copy.getSections().add(sec);
        }
        copy = templateRepository.save(copy);
        saveTemplateVersion(copy, "Duplicated from " + src.getCode(), actor);
        auditService.log("TEMPLATE_DUPLICATED", "TEMPLATE", copy.getId(), "Duplicated template " + src.getName(), null);
        return copy;
    }

    @Transactional
    public OfferLetterTemplate archiveTemplate(Long id, boolean archived) {
        OfferLetterTemplate tpl = getTemplate(id);
        tpl.setArchived(archived);
        if (archived) tpl.setActive(false);
        tpl = templateRepository.save(tpl);
        auditService.log("TEMPLATE_ARCHIVED", "TEMPLATE", tpl.getId(),
                (archived ? "Archived" : "Unarchived") + " template " + tpl.getName(), null);
        return tpl;
    }

    public List<TemplateVersion> getVersions(Long templateId) {
        return versionRepository.findByTemplateIdOrderByVersionNumberDesc(templateId);
    }

    public List<JobResponsibility> listResponsibilities(Long departmentId, Long designationId) {
        if (departmentId != null && designationId != null) {
            List<JobResponsibility> specific = responsibilityRepository
                    .findByDepartmentIdAndDesignationIdAndActiveTrueOrderBySortOrderAscIdAsc(departmentId, designationId);
            if (!specific.isEmpty()) return specific;
            return responsibilityRepository.findByDepartmentIdAndDesignationIsNullAndActiveTrueOrderBySortOrderAscIdAsc(departmentId);
        }
        if (departmentId != null) {
            return responsibilityRepository.findByDepartmentIdAndActiveTrueOrderBySortOrderAscIdAsc(departmentId);
        }
        return responsibilityRepository.findAll();
    }

    @Transactional
    public JobResponsibility createResponsibility(ResponsibilityRequest req) {
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        Designation des = req.designationId() != null ? designationRepository.findById(req.designationId()).orElse(null) : null;
        JobResponsibility r = new JobResponsibility();
        r.setDepartment(dept);
        r.setDesignation(des);
        r.setTitle(req.title().trim());
        r.setDescription(req.description().trim());
        r.setSortOrder(req.sortOrder());
        r.setDefault(req.isDefault());
        r.setActive(req.active() == null || req.active());
        return responsibilityRepository.save(r);
    }

    @Transactional
    public JobResponsibility updateResponsibility(Long id, ResponsibilityRequest req) {
        JobResponsibility r = responsibilityRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Responsibility not found"));
        r.setTitle(req.title().trim());
        r.setDescription(req.description().trim());
        r.setSortOrder(req.sortOrder());
        r.setDefault(req.isDefault());
        if (req.active() != null) r.setActive(req.active());
        return responsibilityRepository.save(r);
    }

    @Transactional
    public void deleteResponsibility(Long id) {
        JobResponsibility r = responsibilityRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Responsibility not found"));
        r.setActive(false);
        responsibilityRepository.save(r);
    }

    public List<TermsClause> listTerms(Long departmentId) {
        if (departmentId != null) {
            return termsClauseRepository.findByDepartmentIdOrderBySortOrderAscIdAsc(departmentId);
        }
        return termsClauseRepository.findAllByOrderByDepartmentIdAscSortOrderAsc();
    }

    @Transactional
    public TermsClause createTerm(TermsClauseRequest req) {
        TermsClause tc = new TermsClause();
        tc.setCode(req.code() != null && !req.code().isBlank()
                ? req.code().trim().toUpperCase()
                : "TERM_" + System.currentTimeMillis());
        tc.setSectionKey(req.sectionKey().trim().toUpperCase());
        tc.setSectionTitle(req.sectionTitle().trim());
        tc.setDepartment(req.departmentId() != null ? departmentRepository.findById(req.departmentId()).orElse(null) : null);
        tc.setDesignation(req.designationId() != null ? designationRepository.findById(req.designationId()).orElse(null) : null);
        tc.setContent(req.content());
        tc.setSortOrder(req.sortOrder());
        tc.setEnabled(req.enabled());
        return termsClauseRepository.save(tc);
    }

    @Transactional
    public TermsClause updateTerm(Long id, TermsClauseRequest req) {
        TermsClause tc = termsClauseRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Terms clause not found"));
        tc.setSectionKey(req.sectionKey().trim().toUpperCase());
        tc.setSectionTitle(req.sectionTitle().trim());
        tc.setDepartment(req.departmentId() != null ? departmentRepository.findById(req.departmentId()).orElse(null) : null);
        tc.setDesignation(req.designationId() != null ? designationRepository.findById(req.designationId()).orElse(null) : null);
        tc.setContent(req.content());
        tc.setSortOrder(req.sortOrder());
        tc.setEnabled(req.enabled());
        return termsClauseRepository.save(tc);
    }

    @Transactional
    public void deleteTerm(Long id) {
        termsClauseRepository.deleteById(id);
    }

    private void applyTemplate(OfferLetterTemplate tpl, TemplateRequest req, Department dept, Designation des, CompensationStructure comp) {
        tpl.setName(req.name().trim());
        tpl.setDepartment(dept);
        tpl.setDesignation(des);
        tpl.setEmploymentType(req.employmentType());
        tpl.setHeaderTitle(req.headerTitle().trim());
        tpl.setSubjectTemplate(req.subjectTemplate().trim());
        tpl.setIntroText(req.introText());
        tpl.setFooterText(req.footerText());
        tpl.setDefaultCompensation(comp);
        if (req.active() != null) tpl.setActive(req.active());
        if (req.sections() != null) {
            replaceSections(tpl, req.sections());
        }
    }

    private void replaceSections(OfferLetterTemplate tpl, List<SectionInput> sections) {
        tpl.getSections().clear();
        for (SectionInput in : sections) {
            OfferLetterSection sec = new OfferLetterSection();
            sec.setTemplate(tpl);
            sec.setSectionKey(in.sectionKey() != null && !in.sectionKey().isBlank()
                    ? in.sectionKey().trim().toUpperCase()
                    : "SEC_" + in.sortOrder());
            sec.setSectionTitle(in.sectionTitle().trim());
            sec.setContent(in.content());
            sec.setSortOrder(in.sortOrder());
            sec.setEnabled(in.enabled());
            sec.setPageBreakBefore(in.pageBreakBefore());
            tpl.getSections().add(sec);
        }
    }

    private void saveTemplateVersion(OfferLetterTemplate tpl, String summary, UserPrincipal actor) {
        try {
            TemplateVersion tv = new TemplateVersion();
            tv.setTemplateId(tpl.getId());
            tv.setVersionNumber(tpl.getCurrentVersion());
            tv.setSnapshotJson(objectMapper.writeValueAsString(Map.of(
                    "name", tpl.getName(),
                    "headerTitle", tpl.getHeaderTitle(),
                    "subjectTemplate", tpl.getSubjectTemplate(),
                    "introText", tpl.getIntroText() != null ? tpl.getIntroText() : "",
                    "footerText", tpl.getFooterText() != null ? tpl.getFooterText() : "",
                    "sections", tpl.getSections()
            )));
            tv.setChangeSummary(summary);
            tv.setCreatedBy(actor != null ? actor.getId() : null);
            versionRepository.save(tv);
        } catch (Exception e) {
            throw new RuntimeException("Failed to snapshot template version", e);
        }
    }
}
