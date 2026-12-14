package com.nexacraft.hr.report;

import com.nexacraft.hr.common.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/{reportType}")
    @PreAuthorize("hasAuthority('REPORT_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<ReportService.ReportTable> getReport(
            @PathVariable String reportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String candidateStatus,
            @RequestParam(required = false) String offerStatus
    ) {
        return ApiResponse.ok(reportService.buildReport(reportType, fromDate, toDate, departmentId, designationId, employmentType, candidateStatus, offerStatus));
    }

    @GetMapping("/{reportType}/export")
    @PreAuthorize("hasAuthority('REPORT_VIEW') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String reportType,
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String candidateStatus,
            @RequestParam(required = false) String offerStatus
    ) {
        ReportService.ReportTable table = reportService.buildReport(reportType, fromDate, toDate, departmentId, designationId, employmentType, candidateStatus, offerStatus);
        String fmt = format.toLowerCase();
        String baseName = "nexacraft-" + reportType.toLowerCase() + "-report";
        return switch (fmt) {
            case "pdf" -> ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + baseName + ".pdf\"")
                    .body(reportService.exportPdf(table));
            case "xlsx", "excel" -> ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + baseName + ".xlsx\"")
                    .body(reportService.exportExcel(table));
            default -> ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + baseName + ".csv\"")
                    .body(reportService.exportCsv(table));
        };
    }
}
