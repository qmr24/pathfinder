package com.pathfinder.backend.student.service;

import com.pathfinder.backend.exception.InvalidRegistrationStateException;
import com.pathfinder.backend.exception.NicAlreadyRegisteredException;
import java.time.LocalDate;
import java.util.Locale;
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
            Set.of("PENDING", "APPROVED", "REJECTED", "ACTIVE", "SUSPENDED");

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

    @Transactional
    public StudentProfile setSuspended(String adminEmail, UUID profileId, boolean suspended) {
        StudentProfile profile = getStudent(adminEmail, profileId);
        User user = profile.getUser();
        String required = suspended ? "ACTIVE" : "SUSPENDED";
        if (!required.equals(user.getAccountStatus())) {
            throw new InvalidRegistrationStateException(suspended
                    ? "Only active students can be suspended."
                    : "Only suspended students can be reactivated.");
        }
        user.setAccountStatus(suspended ? "SUSPENDED" : "ACTIVE");
        return profile;
    }

    @Transactional
    public StudentProfile updateProfile(String adminEmail, UUID profileId, String firstName,
            String lastName, String phoneNumber, LocalDate dateOfBirth, String address,
            String nic, String school, Short alExamYear) {
        StudentProfile profile = getStudent(adminEmail, profileId);
        String normalizedNic = blankToNull(nic) == null ? null : nic.trim().toUpperCase(Locale.ROOT);
        if (normalizedNic != null
                && studentProfileRepository.existsByNicIgnoreCaseAndIdNot(normalizedNic, profileId)) {
            throw new NicAlreadyRegisteredException("Another student already uses this NIC number.");
        }
        profile.setFirstName(firstName.trim());
        profile.setLastName(lastName.trim());
        profile.setPhoneNumber(blankToNull(phoneNumber));
        profile.setDateOfBirth(dateOfBirth);
        profile.setAddress(blankToNull(address));
        profile.setNic(normalizedNic);
        profile.setSchool(blankToNull(school));
        profile.setAlExamYear(alExamYear);
        return profile;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void requireAdmin(String email) {
        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(admin.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
    }
}
