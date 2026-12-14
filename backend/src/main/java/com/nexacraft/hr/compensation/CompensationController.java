package com.nexacraft.hr.compensation;

import com.nexacraft.hr.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/compensation")
public class CompensationController {
    private final CompensationService service;

    public CompensationController(CompensationService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('COMPENSATION_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<List<CompensationStructure>> list(@RequestParam(required = false) Long departmentId) {
        return ApiResponse.ok(service.list(departmentId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('COMPENSATION_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompensationStructure> get(@PathVariable Long id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('COMPENSATION_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompensationStructure> create(@Valid @RequestBody CompensationService.CompensationRequest req) {
        return ApiResponse.ok("Compensation structure created", service.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('COMPENSATION_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompensationStructure> update(
            @PathVariable Long id,
            @Valid @RequestBody CompensationService.CompensationRequest req
    ) {
        return ApiResponse.ok("Compensation structure updated", service.update(id, req));
    }

    @PutMapping("/slabs/{structureId}")
    @PreAuthorize("hasAuthority('COMPENSATION_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompensationStructure> updateSlabs(
            @PathVariable Long structureId,
            @RequestBody List<CompensationService.SlabInput> slabs
    ) {
        return ApiResponse.ok("Slabs updated", service.replaceSlabs(structureId, slabs));
    }

    @PostMapping("/calculate")
    @PreAuthorize("hasAuthority('COMPENSATION_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompensationService.CalculationResult> calculate(@RequestBody CompensationService.CalculateRequest req) {
        return ApiResponse.ok(service.calculate(req));
    }
}
