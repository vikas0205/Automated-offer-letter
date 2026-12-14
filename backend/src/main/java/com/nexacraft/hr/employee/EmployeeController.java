package com.nexacraft.hr.employee;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('EMPLOYEE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<EmployeeService.EmployeeDto>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(employeeService.list(departmentId, status, search, page, size, principal));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('EMPLOYEE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<EmployeeService.EmployeeDto> get(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(employeeService.get(id, principal));
    }

    @PostMapping("/from-candidate/{candidateId}")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<EmployeeService.EmployeeDto> convertFromCandidate(
            @PathVariable Long candidateId,
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long offerId = body != null && body.get("offerLetterId") != null
                ? Long.valueOf(String.valueOf(body.get("offerLetterId"))) : null;
        LocalDate joiningDate = body != null && body.get("joiningDate") != null
                ? LocalDate.parse(String.valueOf(body.get("joiningDate"))) : null;
        return ApiResponse.ok("Candidate converted to employee",
                employeeService.convertFromCandidate(candidateId, offerId, joiningDate, principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<EmployeeService.EmployeeDto> update(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Employee updated", employeeService.update(
                id,
                body.get("employmentStatus"),
                body.get("workLocation"),
                body.get("reportingManager"),
                body.get("notes"),
                principal
        ));
    }
}
