package com.pathfinder.backend.resource.service;

import com.pathfinder.backend.academic.audience.AudienceService;
import com.pathfinder.backend.academic.audience.TargetRequest;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.resource.entity.StudyMaterial;
import com.pathfinder.backend.resource.repository.StudyMaterialRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudyMaterialService {
    private final StudyMaterialRepository materialRepository;
    private final UserRepository userRepository;

    private final AudienceService audiences;

    public StudyMaterialService(StudyMaterialRepository materialRepository,
            UserRepository userRepository, AudienceService audiences) {
        this.audiences = audiences;
        this.materialRepository = materialRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<StudyMaterial> listForAdmin(String email) {
        requireAdmin(email);
        return materialRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<StudyMaterial> listForStudent(String email) {
        User student = userRepository.findByEmail(email)
                .filter(user -> "STUDENT".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        AudienceService.Scope scope = audiences.scopeOf(student.getId());
        return materialRepository.findAllByPublishedTrueOrderByCreatedAtDesc().stream()
                .filter(scope::includes)
                .toList();
    }

    @Transactional
    public StudyMaterial create(String email, String title, String description,
            String fileName, String filePath, String fileType, Long fileSize,
            String category, boolean published, TargetRequest target) {
        User admin = requireAdmin(email);
        StudyMaterial material = new StudyMaterial(title.trim(), normalize(description),
                fileName.trim(), filePath.trim(), fileType.trim(), fileSize,
                normalize(category), admin);
        material.setPublished(published);
        audiences.apply(material, target);
        return materialRepository.save(material);
    }

    @Transactional
    public StudyMaterial update(String email, UUID id, String title, String description,
            String fileName, String filePath, String fileType, Long fileSize,
            String category, TargetRequest target) {
        requireAdmin(email);
        StudyMaterial material = find(id);
        material.update(title.trim(), normalize(description), fileName.trim(),
                filePath.trim(), fileType.trim(), fileSize, normalize(category));
        audiences.apply(material, target);
        return materialRepository.save(material);
    }

    @Transactional
    public StudyMaterial setPublished(String email, UUID id, boolean published) {
        requireAdmin(email);
        StudyMaterial material = find(id);
        material.setPublished(published);
        return materialRepository.save(material);
    }

    @Transactional
    public void delete(String email, UUID id) {
        requireAdmin(email);
        materialRepository.delete(find(id));
    }

    private StudyMaterial find(UUID id) {
        return materialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resource not found."));
    }

    private User requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
        return user;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
