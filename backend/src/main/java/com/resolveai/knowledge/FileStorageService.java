package com.resolveai.knowledge;

import java.io.InputStream;
import java.util.UUID;

/**
 * Abstraction for knowledge-base file storage (local storage/ in MVP, S3-compatible ready).
 */
public interface FileStorageService {

    String store(UUID organizationId, String sanitizedFilename, InputStream content, long sizeBytes);

    InputStream load(String storagePath);

    void delete(String storagePath);
}
