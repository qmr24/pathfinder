package com.pathfinder.backend.announcement.controller;

import com.pathfinder.backend.announcement.entity.Announcement;
import com.pathfinder.backend.announcement.service.AnnouncementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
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
public class AnnouncementController {
    private final AnnouncementService service;

    public AnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/announcements")
    public List<AnnouncementResponse> adminList(Authentication authentication) {
        return service.listForAdmin(authentication.getName()).stream()
                .map(AnnouncementResponse::from).toList();
    }

    @GetMapping("/api/student/announcements")
    public ResponseEntity<List<AnnouncementResponse>> studentList() {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
                .body(service.listForStudent().stream().map(AnnouncementResponse::from).toList());
    }

    @PostMapping("/api/admin/announcements")
    public ResponseEntity<AnnouncementResponse> create(Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request) {
        Announcement announcement = service.create(authentication.getName(), request.title(),
                request.content(), request.expiresAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(AnnouncementResponse.from(announcement));
    }

    @PutMapping("/api/admin/announcements/{id}")
    public AnnouncementResponse update(Authentication authentication, @PathVariable UUID id,
            @Valid @RequestBody AnnouncementRequest request) {
        return AnnouncementResponse.from(service.update(authentication.getName(), id,
                request.title(), request.content(), request.expiresAt()));
    }

    @PatchMapping("/api/admin/announcements/{id}/publication")
    public AnnouncementResponse publication(Authentication authentication, @PathVariable UUID id,
            @Valid @RequestBody PublicationRequest request) {
        return AnnouncementResponse.from(service.setPublished(authentication.getName(), id, request.published()));
    }

    public record AnnouncementRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 20000) String content,
            OffsetDateTime expiresAt) {}

    public record PublicationRequest(boolean published) {}

    public record AnnouncementResponse(UUID id, String title, String content,
            boolean published, OffsetDateTime publishedAt, OffsetDateTime expiresAt,
            OffsetDateTime createdAt) {
        static AnnouncementResponse from(Announcement announcement) {
            return new AnnouncementResponse(announcement.getId(), announcement.getTitle(),
                    announcement.getContent(), announcement.isPublished(),
                    announcement.getPublishedAt(), announcement.getExpiresAt(),
                    announcement.getCreatedAt());
        }
    }
}
