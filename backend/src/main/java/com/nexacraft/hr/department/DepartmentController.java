package com.nexacraft.hr.department;

import com.nexacraft.hr.audit.AuditService;
import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.Exceptions;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DepartmentController {
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final AuditService auditService;

    public DepartmentController(
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            AuditService auditService
    ) {
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.auditService = auditService;
    }

    public record UpdateDepartmentRequest(
            String description,
            String defaultWorkMode,
            String defaultWorkingDays,
            String defaultWorkingHours,
            Integer defaultNoticePeriodDays,
            Boolean active
    ) {}

    public record CreateDesignationRequest(
            @NotNull Long departmentId,
            @NotBlank String name,
            String code,
            String description,
            String defaultEmploymentType,
            Boolean custom
    ) {}

    public record UpdateDesignationRequest(
            @NotBlank String name,
            String description,
            String defaultEmploymentType,
            Boolean active
    ) {}

    @GetMapping("/departments")
    public ApiResponse<List<Department>> listDepartments() {
        return ApiResponse.ok(departmentRepository.findByActiveTrueOrderByIdAsc());
    }

    @GetMapping("/departments/{id}")
    public ApiResponse<Department> getDepartment(@PathVariable Long id) {
        return ApiResponse.ok(departmentRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found")));
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasAuthority('DEPARTMENT_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Department> updateDepartment(@PathVariable Long id, @RequestBody UpdateDepartmentRequest req) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        if (req.description() != null) d.setDescription(req.description());
        if (req.defaultWorkMode() != null) d.setDefaultWorkMode(req.defaultWorkMode());
        if (req.defaultWorkingDays() != null) d.setDefaultWorkingDays(req.defaultWorkingDays());
        if (req.defaultWorkingHours() != null) d.setDefaultWorkingHours(req.defaultWorkingHours());
        if (req.defaultNoticePeriodDays() != null) d.setDefaultNoticePeriodDays(req.defaultNoticePeriodDays());
        if (req.active() != null) d.setActive(req.active());
        d = departmentRepository.save(d);
        auditService.log("DEPARTMENT_UPDATED", "DEPARTMENT", d.getId(), "Updated department " + d.getName(), null);
        return ApiResponse.ok("Department updated", d);
    }

    @GetMapping("/designations")
    public ApiResponse<List<Designation>> listDesignations(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        if (departmentId != null) {
            return ApiResponse.ok(includeInactive
                    ? designationRepository.findByDepartmentIdOrderByIdAsc(departmentId)
                    : designationRepository.findByDepartmentIdAndActiveTrueOrderByIdAsc(departmentId));
        }
        return ApiResponse.ok(designationRepository.findAll());
    }

    @GetMapping("/designations/{id}")
    public ApiResponse<Designation> getDesignation(@PathVariable Long id) {
        return ApiResponse.ok(designationRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found")));
    }

    @PostMapping("/designations")
    @PreAuthorize("hasAuthority('DEPARTMENT_MANAGE') or hasRole('SUPER_ADMIN') or hasAuthority('CANDIDATE_MANAGE')")
    public ApiResponse<Designation> createDesignation(@Valid @RequestBody CreateDesignationRequest req) {
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Department not found"));
        if (designationRepository.existsByDepartmentIdAndNameIgnoreCase(dept.getId(), req.name().trim())) {
            throw new Exceptions.DuplicateResourceException("Designation already exists in " + dept.getName());
        }
        Designation des = new Designation();
        des.setDepartment(dept);
        des.setName(req.name().trim());
        String code = (req.code() != null && !req.code().isBlank())
                ? req.code().trim().toUpperCase()
                : dept.getCode().substring(0, Math.min(4, dept.getCode().length())) + "_" +
                  req.name().trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        des.setCode(code);
        des.setDescription(req.description());
        des.setDefaultEmploymentType(req.defaultEmploymentType());
        des.setCustom(Boolean.TRUE.equals(req.custom()));
        des.setActive(true);
        des = designationRepository.save(des);
        auditService.log("DESIGNATION_CREATED", "DESIGNATION", des.getId(), "Created designation " + des.getName(), null);
        return ApiResponse.ok("Designation created", des);
    }

    @PutMapping("/designations/{id}")
    @PreAuthorize("hasAuthority('DEPARTMENT_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Designation> updateDesignation(@PathVariable Long id, @Valid @RequestBody UpdateDesignationRequest req) {
        Designation des = designationRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found"));
        des.setName(req.name().trim());
        if (req.description() != null) des.setDescription(req.description());
        if (req.defaultEmploymentType() != null) des.setDefaultEmploymentType(req.defaultEmploymentType());
        if (req.active() != null) des.setActive(req.active());
        des = designationRepository.save(des);
        auditService.log("DESIGNATION_UPDATED", "DESIGNATION", des.getId(), "Updated designation " + des.getName(), null);
        return ApiResponse.ok("Designation updated", des);
    }

    @DeleteMapping("/designations/{id}")
    @PreAuthorize("hasAuthority('DEPARTMENT_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> disableDesignation(@PathVariable Long id) {
        Designation des = designationRepository.findById(id)
                .orElseThrow(() -> new Exceptions.ResourceNotFoundException("Designation not found"));
        des.setActive(false);
        designationRepository.save(des);
        auditService.log("DESIGNATION_DISABLED", "DESIGNATION", des.getId(), "Deactivated designation " + des.getName(), null);
        return ApiResponse.ok("Designation deactivated", null);
    }
}
