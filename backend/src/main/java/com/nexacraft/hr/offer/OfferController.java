package com.nexacraft.hr.offer;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.common.PageResponse;
import com.nexacraft.hr.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/offers")
public class OfferController {
    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<OfferService.OfferDto>> list(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(offerService.list(departmentId, status, candidateId, search, page, size, principal));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDetailDto> getDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(offerService.getDetail(id, principal));
    }

    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('OFFER_DRAFT') or hasRole('SUPER_ADMIN')")
    public ApiResponse<Map<String, String>> preview(
            @Valid @RequestBody OfferService.OfferRequest req,
            HttpServletRequest httpReq
    ) {
        return ApiResponse.ok(offerService.generateLivePreview(req, buildBaseApiUrl(httpReq)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('OFFER_DRAFT') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> createDraft(
            @Valid @RequestBody OfferService.OfferRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        return ApiResponse.ok("Offer letter draft created", offerService.createDraft(req, principal, buildBaseApiUrl(httpReq)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('OFFER_DRAFT') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> updateDraft(
            @PathVariable Long id,
            @Valid @RequestBody OfferService.OfferRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        return ApiResponse.ok("Offer letter updated", offerService.updateDraft(id, req, principal, buildBaseApiUrl(httpReq)));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('OFFER_DRAFT') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> submit(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Long approverId = body != null && body.get("approverId") != null
                ? Long.valueOf(String.valueOf(body.get("approverId"))) : null;
        String comments = body != null && body.get("comments") != null ? String.valueOf(body.get("comments")) : null;
        return ApiResponse.ok("Offer submitted for approval", offerService.submitForApproval(id, approverId, comments, principal));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('OFFER_APPROVE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> approve(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        String comments = body != null ? body.get("comments") : null;
        return ApiResponse.ok("Offer letter approved", offerService.approve(id, comments, principal, buildBaseApiUrl(httpReq)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('OFFER_APPROVE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> reject(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Offer letter rejected", offerService.reject(id, body.get("comments"), principal));
    }

    @PostMapping("/{id}/generate")
    @PreAuthorize("hasAuthority('OFFER_DRAFT') or hasAuthority('OFFER_APPROVE') or hasAuthority('OFFER_ISSUE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> generate(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        return ApiResponse.ok("PDF and DOCX generated", offerService.generateDocuments(id, principal, buildBaseApiUrl(httpReq)));
    }

    @PostMapping("/{id}/issue")
    @PreAuthorize("hasAuthority('OFFER_ISSUE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> issue(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        return ApiResponse.ok("Official offer letter issued", offerService.issue(id, principal, buildBaseApiUrl(httpReq)));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAuthority('OFFER_ACCEPTANCE') or hasAuthority('OFFER_ISSUE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> accept(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String status = body.get("acceptanceStatus") != null ? String.valueOf(body.get("acceptanceStatus")) : "ACCEPTED";
        String comments = body.get("comments") != null ? String.valueOf(body.get("comments")) : null;
        boolean onboard = Boolean.TRUE.equals(body.get("onboardingCompleted"));
        return ApiResponse.ok("Acceptance status recorded", offerService.recordAcceptance(id, status, comments, onboard, principal));
    }

    @PostMapping("/{id}/signed-copy")
    @PreAuthorize("hasAuthority('OFFER_ACCEPTANCE') or hasAuthority('OFFER_ISSUE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<OfferService.OfferDto> uploadSignedCopy(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Signed offer copy uploaded", offerService.uploadSignedCopy(id, file, principal));
    }

    @GetMapping("/{id}/signed-copy/download")
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<Resource> downloadSignedCopy(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        Resource res = offerService.downloadSignedCopy(id, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"signed-offer-" + id + "\"")
                .body(res);
    }

    @GetMapping("/{id}/download/pdf")
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<Resource> downloadPdf(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        OfferLetter o = offerService.findScoped(id, principal);
        Resource res = offerService.downloadPdf(id, principal, buildBaseApiUrl(httpReq));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + o.getOfferNumber() + ".pdf\"")
                .body(res);
    }

    @GetMapping("/{id}/download/docx")
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<Resource> downloadDocx(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpReq
    ) {
        OfferLetter o = offerService.findScoped(id, principal);
        Resource res = offerService.downloadDocx(id, principal, buildBaseApiUrl(httpReq));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + o.getOfferNumber() + ".docx\"")
                .body(res);
    }

    @GetMapping("/{id}/versions")
    @PreAuthorize("hasAuthority('OFFER_VIEW') or hasRole('SUPER_ADMIN')")
    public ApiResponse<List<DocumentVersion>> versions(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(offerService.getVersions(id, principal));
    }

    private String buildBaseApiUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        String host = req.getServerName();
        int port = req.getServerPort();
        String portStr = ((scheme.equals("http") && port == 80) || (scheme.equals("https") && port == 443)) ? "" : ":" + port;
        return scheme + "://" + host + portStr + "/api";
    }
}
