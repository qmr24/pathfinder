package com.pathfinder.backend.student.service;

import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentProfileService {
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;

    public StudentProfileService(UserRepository userRepository,
            StudentProfileRepository studentProfileRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    @Transactional(readOnly = true)
    public StudentProfile getOwnProfile(String email) {
        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        if (!"STUDENT".equals(student.getRole())) {
            throw new AccessDeniedException("Student account required.");
        }
        return studentProfileRepository.findByUserId(student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }
}
