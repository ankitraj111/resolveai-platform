package com.resolveai.knowledge;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Organization-scoped REST endpoints for uploading, listing, inspecting, and deleting PDF documents.
 */
@RestController
@RequestMapping("/api/knowledge/documents")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<KnowledgeService.KnowledgeDocumentDto> upload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(knowledgeService.uploadAndProcess(file));
    }

    @GetMapping
    public List<KnowledgeService.KnowledgeDocumentDto> list() {
        return knowledgeService.listDocuments();
    }

    @GetMapping("/{id}")
    public KnowledgeService.KnowledgeDocumentDto get(@PathVariable UUID id) {
        return knowledgeService.getDocument(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        knowledgeService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }
}
