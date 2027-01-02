package com.pathfinder.backend.announcement.service;

import com.pathfinder.backend.announcement.entity.Announcement;
import com.pathfinder.backend.announcement.repository.AnnouncementRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class AnnouncementService {
    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository, UserRepository userRepository) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Announcement> listForAdmin(String email) {
        requireAdmin(email);
        return announcementRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<Announcement> listForStudent() {
        return announcementRepository.findVisibleToStudents(OffsetDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public Announcement create(String email, String title, String content, OffsetDateTime expiresAt) {
        User admin = requireAdmin(email);
        validateExpiry(expiresAt, OffsetDateTime.now(ZoneOffset.UTC));
        return announcementRepository.save(new Announcement(title.trim(), content.trim(), admin, expiresAt));
    }

    @Transactional
    public Announcement update(String email, UUID id, String title, String content, OffsetDateTime expiresAt) {
        requireAdmin(email);
        Announcement announcement = find(id);
        validateExpiry(expiresAt, announcement.getPublishedAt() == null
                ? announcement.getCreatedAt() : announcement.getPublishedAt());
        announcement.update(title.trim(), content.trim(), expiresAt);
        return announcementRepository.save(announcement);
    }

    @Transactional
    public Announcement setPublished(String email, UUID id, boolean published) {
        requireAdmin(email);
        Announcement announcement = find(id);
        if (published) {
            validateExpiry(announcement.getExpiresAt(), OffsetDateTime.now(ZoneOffset.UTC));
            announcement.publish();
        } else {
            announcement.unpublish();
        }
        return announcementRepository.save(announcement);
    }

    private Announcement find(UUID id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
    }

    private User requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
        return user;
    }

    private void validateExpiry(OffsetDateTime expiresAt, OffsetDateTime reference) {
        if (expiresAt != null && reference != null && !expiresAt.isAfter(reference)) {
            throw new IllegalArgumentException("Announcement expiry must be in the future.");
        }
    }
}
