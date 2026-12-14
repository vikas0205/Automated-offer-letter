package com.nexacraft.hr.candidate;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {
    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CANDIDATE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<CandidateService.CandidateDto>> list(
            @RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(candidateService.search(archived, departmentId, designationId, status, fromDate, toDate, search, page, size, principal));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAuthority('CANDIDATE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<CandidateService.CandidateDto>> search(
            @RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long designationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(candidateService.search(archived, departmentId, designationId, status, fromDate, toDate, q, page, size, principal));
    }

    @GetMapping("/check-duplicate")
    @PreAuthorize("hasAuthority('CANDIDATE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Map<String, Object>> checkDuplicate(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Long excludeId
    ) {
        return ApiResponse.ok(candidateService.checkDuplicate(email, phone, excludeId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CANDIDATE_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateService.CandidateProfileDto> getProfile(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(candidateService.getProfile(id, principal));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateService.CandidateDto> create(
            @Valid @RequestBody CandidateService.CandidateRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Candidate registered successfully", candidateService.create(req, principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateService.CandidateDto> update(
            @PathVariable Long id,
            @Valid @RequestBody CandidateService.CandidateRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Candidate updated successfully", candidateService.update(id, req, principal));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateService.CandidateDto> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Candidate status updated",
                candidateService.updateStatus(id, body.get("status"), body.get("feedback"), principal));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateService.CandidateDto> archive(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean archived = !Boolean.FALSE.equals(body.get("archived"));
        return ApiResponse.ok(archived ? "Candidate archived" : "Candidate restored",
                candidateService.archive(id, archived, principal));
    }

    @PostMapping("/{id}/documents")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CandidateDocument> uploadDocument(
            @PathVariable Long id,
            @RequestParam(defaultValue = "SUPPORTING_DOC") String documentType,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Document uploaded", candidateService.uploadDocument(id, documentType, file, principal));
    }

    @GetMapping("/documents/{docId}/download")
    @PreAuthorize("hasAuthority('CANDIDATE_VIEW') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long docId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        CandidateDocument doc = candidateService.getDocument(docId, principal);
        Resource res = candidateService.loadDocumentResource(doc);
        MediaType mt = doc.getContentType() != null ? MediaType.parseMediaType(doc.getContentType()) : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .contentType(mt)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                .body(res);
    }

    @PostMapping("/{id}/interviews")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<InterviewRecord> addInterview(
            @PathVariable Long id,
            @Valid @RequestBody CandidateService.InterviewRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Interview recorded", candidateService.addInterview(id, req, principal));
    }

    @PutMapping("/interviews/{interviewId}")
    @PreAuthorize("hasAuthority('CANDIDATE_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<InterviewRecord> updateInterview(
            @PathVariable Long interviewId,
            @Valid @RequestBody CandidateService.InterviewRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Interview updated", candidateService.updateInterview(interviewId, req, principal));
    }
}
