package com.nexacraft.hr.template;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TemplateController {
    private final TemplateService service;

    public TemplateController(TemplateService service) {
        this.service = service;
    }

    @GetMapping("/templates")
    public ApiResponse<List<OfferLetterTemplate>> listTemplates(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "false") boolean includeArchived
    ) {
        return ApiResponse.ok(service.listTemplates(departmentId, includeArchived));
    }

    @GetMapping("/templates/{id}")
    public ApiResponse<OfferLetterTemplate> getTemplate(@PathVariable Long id) {
        return ApiResponse.ok(service.getTemplate(id));
    }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferLetterTemplate> createTemplate(
            @Valid @RequestBody TemplateService.TemplateRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Template created", service.createTemplate(req, principal));
    }

    @PutMapping("/templates/{id}")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferLetterTemplate> updateTemplate(
            @PathVariable Long id,
            @Valid @RequestBody TemplateService.TemplateRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Template updated", service.updateTemplate(id, req, principal));
    }

    @PutMapping("/templates/{id}/sections")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferLetterTemplate> updateSections(
            @PathVariable Long id,
            @RequestBody List<TemplateService.SectionInput> sections,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Template sections updated", service.updateSections(id, sections, principal));
    }

    @PostMapping("/templates/{id}/duplicate")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferLetterTemplate> duplicateTemplate(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Template duplicated", service.duplicateTemplate(id, principal));
    }

    @PatchMapping("/templates/{id}/archive")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferLetterTemplate> archiveTemplate(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean archived = !Boolean.FALSE.equals(body.get("archived"));
        return ApiResponse.ok("Template archive status updated", service.archiveTemplate(id, archived));
    }

    @GetMapping("/templates/{id}/versions")
    public ApiResponse<List<TemplateVersion>> getVersions(@PathVariable Long id) {
        return ApiResponse.ok(service.getVersions(id));
    }

    @GetMapping("/responsibilities")
    public ApiResponse<List<JobResponsibility>> listResponsibilities(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId
    ) {
        return ApiResponse.ok(service.listResponsibilities(departmentId, designationId));
    }

    @PostMapping("/responsibilities")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN') or hasAuthority('OFFER_DRAFT')")
    public ApiResponse<JobResponsibility> createResponsibility(@Valid @RequestBody TemplateService.ResponsibilityRequest req) {
        return ApiResponse.ok("Responsibility created", service.createResponsibility(req));
    }

    @PutMapping("/responsibilities/{id}")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<JobResponsibility> updateResponsibility(
            @PathVariable Long id,
            @Valid @RequestBody TemplateService.ResponsibilityRequest req
    ) {
        return ApiResponse.ok("Responsibility updated", service.updateResponsibility(id, req));
    }

    @DeleteMapping("/responsibilities/{id}")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> deleteResponsibility(@PathVariable Long id) {
        service.deleteResponsibility(id);
        return ApiResponse.ok("Responsibility removed", null);
    }

    @GetMapping("/terms")
    public ApiResponse<List<TermsClause>> listTerms(@RequestParam(required = false) Long departmentId) {
        return ApiResponse.ok(service.listTerms(departmentId));
    }

    @PostMapping("/terms")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<TermsClause> createTerm(@Valid @RequestBody TemplateService.TermsClauseRequest req) {
        return ApiResponse.ok("Terms clause created", service.createTerm(req));
    }

    @PutMapping("/terms/{id}")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<TermsClause> updateTerm(
            @PathVariable Long id,
            @Valid @RequestBody TemplateService.TermsClauseRequest req
    ) {
        return ApiResponse.ok("Terms clause updated", service.updateTerm(id, req));
    }

    @DeleteMapping("/terms/{id}")
    @PreAuthorize("hasAuthority('TEMPLATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> deleteTerm(@PathVariable Long id) {
        service.deleteTerm(id);
        return ApiResponse.ok("Terms clause deleted", null);
    }
}
