package com.pathfinder.backend.academic.subject.service;

import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public SubjectService(
            SubjectRepository subjectRepository,
            UserRepository userRepository) {
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Subject createSubject(
            String adminEmail,
            String code,
            String name,
            String description) {

        requireAdmin(adminEmail);

        String normalizedCode = normalizeCode(code);

        if (subjectRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new IllegalArgumentException(
                    "A subject with this code already exists."
            );
        }

        Subject subject = new Subject(
                normalizedCode,
                name.trim(),
                normalizeDescription(description)
        );

        return subjectRepository.save(subject);
    }

    @Transactional(readOnly = true)
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Subject> getActiveSubjects() {
        return subjectRepository.findAllByActiveTrueOrderByNameAsc();
    }

    @Transactional
    public Subject updateSubject(
            String adminEmail,
            UUID subjectId,
            String code,
            String name,
            String description) {

        requireAdmin(adminEmail);

        Subject subject = findSubject(subjectId);
        String normalizedCode = normalizeCode(code);

        subjectRepository.findByCodeIgnoreCase(normalizedCode)
                .filter(existing -> !existing.getId().equals(subjectId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "A subject with this code already exists."
                    );
                });

        subject.setCode(normalizedCode);
        subject.setName(name.trim());
        subject.setDescription(normalizeDescription(description));

        return subjectRepository.save(subject);
    }

    @Transactional
    public Subject setSubjectActive(
            String adminEmail,
            UUID subjectId,
            boolean active) {

        requireAdmin(adminEmail);

        Subject subject = findSubject(subjectId);
        subject.setActive(active);

        return subjectRepository.save(subject);
    }

    private Subject findSubject(UUID subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Subject not found."
                ));
    }

    private void requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Administrator account not found."
                ));

        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException(
                    "Only administrators can manage subjects."
            );
        }
    }

    private String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(
                    "Subject code is required."
            );
        }

        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeDescription(String description) {
        return description == null || description.isBlank()
                ? null
                : description.trim();
    }
}
