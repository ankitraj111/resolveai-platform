package com.resolveai.knowledge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/**
 * Local filesystem implementation of {@link FileStorageService} with filename sanitization,
 * stream-level size enforcement, and path-traversal guards.
 */
@Service
public class LocalFileStorageService implements FileStorageService {

    private final Path rootDir;
    private final long maxFileSizeBytes;

    public LocalFileStorageService(
            @Value("${app.storage.dir:../storage}") String storageDir,
            KnowledgeProperties knowledgeProperties
    ) {
        this.rootDir = Path.of(storageDir).toAbsolutePath().normalize();
        this.maxFileSizeBytes = knowledgeProperties.maxFileSizeBytes();
    }

    @Override
    public String store(UUID organizationId, String originalFilename, InputStream content, long sizeBytes) {
        if (organizationId == null) {
            throw new KnowledgeProcessingException("Organization ID is required for file storage");
        }
        if (sizeBytes > maxFileSizeBytes) {
            throw new KnowledgeProcessingException("File exceeds maximum allowed size of " + maxFileSizeBytes + " bytes");
        }

        String sanitized = sanitizePdfFilename(originalFilename);
        String relativeKey = organizationId + "/" + UUID.randomUUID() + "_" + sanitized;
        Path target = resolveSafePath(relativeKey);

        try {
            Files.createDirectories(target.getParent());
            copyWithLimit(content, target);
            return relativeKey;
        } catch (IOException ex) {
            deleteQuietly(target);
            throw new KnowledgeProcessingException("Failed to store uploaded file", ex);
        } catch (RuntimeException ex) {
            deleteQuietly(target);
            throw ex;
        }
    }

    @Override
    public InputStream load(String storagePath) {
        Path target = resolveSafePath(storagePath);
        if (!Files.exists(target)) {
            throw new KnowledgeProcessingException("Stored file not found");
        }
        try {
            return Files.newInputStream(target);
        } catch (IOException ex) {
            throw new KnowledgeProcessingException("Failed to read stored file", ex);
        }
    }

    @Override
    public void delete(String storagePath) {
        Path target = resolveSafePath(storagePath);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new KnowledgeProcessingException("Failed to delete stored file", ex);
        }
    }

    static String sanitizePdfFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new KnowledgeProcessingException("Filename must not be blank");
        }
        String baseName = Path.of(originalFilename.replace("\\", "/")).getFileName().toString().trim();
        String cleaned = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!cleaned.toLowerCase(Locale.ROOT).endsWith(".pdf") || cleaned.length() <= 4) {
            throw new KnowledgeProcessingException("Only valid .pdf files are supported");
        }
        return cleaned;
    }

    private Path resolveSafePath(String relativeKey) {
        if (relativeKey == null || relativeKey.isBlank()) {
            throw new KnowledgeProcessingException("Storage path must not be blank");
        }
        Path resolved = rootDir.resolve(relativeKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new KnowledgeProcessingException("Invalid storage path traversal attempt");
        }
        return resolved;
    }

    private void copyWithLimit(InputStream in, Path target) throws IOException {
        byte[] buffer = new byte[8192];
        long totalBytes = 0L;
        try (OutputStream out = Files.newOutputStream(target)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                totalBytes += read;
                if (totalBytes > maxFileSizeBytes) {
                    throw new KnowledgeProcessingException(
                            "Uploaded stream exceeds maximum allowed size of " + maxFileSizeBytes + " bytes"
                    );
                }
                out.write(buffer, 0, read);
            }
        }
    }

    private void deleteQuietly(Path target) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }
}
