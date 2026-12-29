package com.pathfinder.backend.student.service;

import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AdminStudentService {
    private static final Set<String> ACCOUNT_STATUSES =
            Set.of("PENDING", "APPROVED", "REJECTED", "ACTIVE");

    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    public AdminStudentService(StudentProfileRepository studentProfileRepository,
            UserRepository userRepository) {
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentProfile> search(String adminEmail, String query, String status) {
        requireAdmin(adminEmail);
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        if (normalizedQuery != null && normalizedQuery.length() > 100) {
            throw new IllegalArgumentException("Search text cannot exceed 100 characters.");
        }
        String normalizedStatus = status == null || status.isBlank()
                ? null : status.trim().toUpperCase();
        if (normalizedStatus != null && !ACCOUNT_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Select a valid account status.");
        }
        return studentProfileRepository.searchStudents(normalizedQuery, normalizedStatus);
    }

    @Transactional(readOnly = true)
    public StudentProfile getStudent(String adminEmail, UUID profileId) {
        requireAdmin(adminEmail);
        return studentProfileRepository.findByIdAndUser_Role(profileId, "STUDENT")
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
    }

    private void requireAdmin(String email) {
        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(admin.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
    }
}
