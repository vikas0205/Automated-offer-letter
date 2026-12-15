package com.nexacraft.hr.company;

import com.nexacraft.hr.common.ApiResponse;
import com.nexacraft.hr.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/company")
public class CompanySettingsController {
    private final CompanySettingsService service;
    private final FileStorageService fileStorageService;

    public CompanySettingsController(CompanySettingsService service, FileStorageService fileStorageService) {
        this.service = service;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/settings")
    public ApiResponse<CompanySettings> getSettings() {
        return ApiResponse.ok(service.get());
    }

    @PutMapping("/settings")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompanySettings> updateSettings(
            @RequestBody CompanySettingsService.UpdateCompanySettingsRequest req,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Company settings updated", service.update(req, principal));
    }

    @PostMapping("/branding/{assetType}")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE') or hasRole('SUPER_ADMIN')")
    public ApiResponse<CompanySettings> uploadBranding(
            @PathVariable String assetType,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok("Branding asset uploaded", service.uploadBrandingAsset(assetType, file, principal));
    }

    @GetMapping("/branding-asset/{type}")
    public ResponseEntity<Resource> serveBrandingAsset(@PathVariable String type) {
        CompanySettings s = service.get();
        if ("logo".equalsIgnoreCase(type)) {
            Resource res = fileStorageService.loadLogoResourceOrDefault(s.getLogoPath());
            String path = s.getLogoPath();
            MediaType mt = (path != null && (path.endsWith(".jpg") || path.endsWith(".jpeg")))
                    ? MediaType.IMAGE_JPEG : MediaType.IMAGE_PNG;
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                    .contentType(mt)
                    .body(res);
        }
        String path = switch (type.toLowerCase()) {
            case "signature" -> s.getSignatureImagePath();
            case "seal" -> s.getCompanySealPath();
            default -> null;
        };
        if (path == null || path.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        Resource res = fileStorageService.loadAsResource(path);
        MediaType mt = path.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(mt).body(res);
    }
}
