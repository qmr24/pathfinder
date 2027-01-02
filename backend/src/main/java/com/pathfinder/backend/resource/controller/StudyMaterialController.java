package com.pathfinder.backend.resource.controller;

import com.pathfinder.backend.academic.audience.TargetRequest;
import com.pathfinder.backend.resource.entity.StudyMaterial;
import com.pathfinder.backend.resource.service.StudyMaterialService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class StudyMaterialController {
    private final StudyMaterialService service;

    public StudyMaterialController(StudyMaterialService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/resources")
    public List<ResourceResponse> adminList(Authentication authentication) {
        return service.listForAdmin(authentication.getName()).stream()
                .map(ResourceResponse::from).toList();
    }

    @GetMapping("/api/student/resources")
    public List<ResourceResponse> studentList(Authentication authentication) {
        return service.listForStudent(authentication.getName()).stream().map(ResourceResponse::from).toList();
    }

    @PostMapping("/api/admin/resources")
    public ResponseEntity<ResourceResponse> create(Authentication authentication,
            @Valid @RequestBody ResourceRequest request) {
        StudyMaterial resource = service.create(authentication.getName(), request.title(),
                request.description(), request.fileName(), request.filePath(), request.fileType(),
                request.fileSize(), request.category(), request.published(),
                new TargetRequest(request.audience(), request.subjectId(), request.batchYear()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ResourceResponse.from(resource));
    }

    @PutMapping("/api/admin/resources/{id}")
    public ResourceResponse update(Authentication authentication, @PathVariable UUID id,
            @Valid @RequestBody ResourceUpdateRequest request) {
        return ResourceResponse.from(service.update(authentication.getName(), id,
                request.title(), request.description(), request.fileName(), request.filePath(),
                request.fileType(), request.fileSize(), request.category(),
                new TargetRequest(request.audience(), request.subjectId(), request.batchYear())));
    }

    @PatchMapping("/api/admin/resources/{id}/publication")
    public ResourceResponse publication(Authentication authentication, @PathVariable UUID id,
            @Valid @RequestBody PublicationRequest request) {
        return ResourceResponse.from(service.setPublished(authentication.getName(), id, request.published()));
    }

    @DeleteMapping("/api/admin/resources/{id}")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID id) {
        service.delete(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }

    public record ResourceRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String description,
            @NotBlank @Size(max = 255) String fileName,
            @NotBlank @Size(max = 500) String filePath,
            @NotBlank @Size(max = 100) String fileType,
            @NotNull @Positive Long fileSize,
            @Size(max = 100) String category,
            boolean published,
            String audience, UUID subjectId, Integer batchYear) {
        @AssertTrue(message = "Use a valid external HTTPS URL.")
        public boolean isFilePathValid() { return ExternalHttpsUrl.isValid(filePath); }
    }

    public record ResourceUpdateRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String description,
            @NotBlank @Size(max = 255) String fileName,
            @NotBlank @Size(max = 500) String filePath,
            @NotBlank @Size(max = 100) String fileType,
            @NotNull @Positive Long fileSize,
            @Size(max = 100) String category,
            String audience, UUID subjectId, Integer batchYear) {
        @AssertTrue(message = "Use a valid external HTTPS URL.")
        public boolean isFilePathValid() { return ExternalHttpsUrl.isValid(filePath); }
    }

    public record PublicationRequest(boolean published) {}

    public record ResourceResponse(UUID id, String title, String description,
            String fileName, String filePath, String fileType, Long fileSize,
            String category, boolean published, OffsetDateTime createdAt,
            String audience, UUID subjectId, String subjectCode, String subjectName, Short batchYear) {
        static ResourceResponse from(StudyMaterial resource) {
            return new ResourceResponse(resource.getId(), resource.getTitle(),
                    resource.getDescription(), resource.getFileName(), resource.getFilePath(),
                    resource.getFileType(), resource.getFileSize(), resource.getCategory(),
                    resource.isPublished(), resource.getCreatedAt(), resource.getAudience(),
                    resource.getSubject() == null ? null : resource.getSubject().getId(),
                    resource.getSubject() == null ? null : resource.getSubject().getCode(),
                    resource.getSubject() == null ? null : resource.getSubject().getName(),
                    resource.getTargetBatchYear());
        }
    }
}
