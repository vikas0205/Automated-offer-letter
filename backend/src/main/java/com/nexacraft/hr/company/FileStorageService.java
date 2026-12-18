package com.nexacraft.hr.company;

import com.nexacraft.hr.common.Exceptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "png", "jpg", "jpeg", "webp"
    );
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    private final Path baseDir;

    public FileStorageService(@Value("${app.storage.base-dir:./storage}") String baseDirStr) {
        Path preferred = Paths.get(baseDirStr).toAbsolutePath().normalize();
        this.baseDir = initStorageDirectories(preferred);
    }

    private Path initStorageDirectories(Path preferred) {
        try {
            createSubDirs(preferred);
            return preferred;
        } catch (IOException ex) {
            Path fallback = Paths.get(System.getProperty("java.io.tmpdir"), "nexacraft-storage")
                    .toAbsolutePath().normalize();
            try {
                createSubDirs(fallback);
                return fallback;
            } catch (IOException fallbackEx) {
                throw new IllegalStateException("Could not initialize storage directories", fallbackEx);
            }
        }
    }

    private void createSubDirs(Path root) throws IOException {
        Files.createDirectories(root.resolve("uploads"));
        Files.createDirectories(root.resolve("branding"));
        Files.createDirectories(root.resolve("documents"));
    }

    public String storeUploadedFile(MultipartFile file, String subFolder, boolean imagesOnly) {
        if (file == null || file.isEmpty()) {
            throw new Exceptions.BadRequestException("File is required and cannot be empty");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String ext = getExtension(original).toLowerCase();
        if (imagesOnly && !IMAGE_EXTENSIONS.contains(ext)) {
            throw new Exceptions.BadRequestException("Only PNG, JPG, JPEG, or WEBP image files are allowed");
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new Exceptions.BadRequestException("Unsupported file type: ." + ext);
        }

        String safeFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        Path dir = baseDir.resolve(safeFolder).normalize();
        if (!dir.startsWith(baseDir)) {
            throw new Exceptions.BadRequestException("Invalid storage path");
        }
        try {
            Files.createDirectories(dir);
            String storedName = UUID.randomUUID() + "." + ext;
            Path target = dir.resolve(storedName).normalize();
            if (!target.startsWith(dir)) {
                throw new Exceptions.BadRequestException("Invalid target filename");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return safeFolder + "/" + storedName;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store uploaded file", e);
        }
    }

    public String storeGeneratedBytes(byte[] bytes, String subFolder, String filename) {
        String safeFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        String safeName = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dir = baseDir.resolve(safeFolder).normalize();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(safeName).normalize();
            if (!target.startsWith(dir)) {
                throw new Exceptions.BadRequestException("Invalid target path");
            }
            Files.write(target, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return safeFolder + "/" + safeName;
        } catch (IOException e) {
            throw new RuntimeException("Failed to write generated document", e);
        }
    }

    public byte[] readBytes(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return null;
        try {
            Path resolved = resolveSafe(relativePath);
            if (!Files.exists(resolved)) return null;
            return Files.readAllBytes(resolved);
        } catch (IOException e) {
            return null;
        }
    }

    public byte[] readLogoBytesOrDefault(String relativePath) {
        byte[] custom = readBytes(relativePath);
        if (custom != null && custom.length > 0) return custom;
        try {
            ClassPathResource res = new ClassPathResource("branding/nexacraft-logo.png");
            if (res.exists()) return res.getInputStream().readAllBytes();
        } catch (IOException ignored) {}
        return null;
    }

    public Resource loadLogoResourceOrDefault(String relativePath) {
        if (exists(relativePath)) {
            return loadAsResource(relativePath);
        }
        ClassPathResource res = new ClassPathResource("branding/nexacraft-logo.png");
        if (res.exists()) return res;
        throw new Exceptions.ResourceNotFoundException("Default company logo not found");
    }

    public boolean exists(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return false;
        try {
            return Files.exists(resolveSafe(relativePath));
        } catch (Exception e) {
            return false;
        }
    }

    public Resource loadAsResource(String relativePath) {
        try {
            Path resolved = resolveSafe(relativePath);
            Resource res = new UrlResource(resolved.toUri());
            if (!res.exists() || !res.isReadable()) {
                throw new Exceptions.ResourceNotFoundException("File not found: " + relativePath);
            }
            return res;
        } catch (IOException e) {
            throw new Exceptions.ResourceNotFoundException("File not found: " + relativePath);
        }
    }

    private Path resolveSafe(String relativePath) {
        Path resolved = baseDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new Exceptions.BadRequestException("Invalid file path traversal attempt");
        }
        return resolved;
    }

    private String getExtension(String name) {
        int idx = name.lastIndexOf('.');
        return idx >= 0 ? name.substring(idx + 1) : "";
    }
}
