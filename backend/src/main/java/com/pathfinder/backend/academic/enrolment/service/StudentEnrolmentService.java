package com.pathfinder.backend.academic.enrolment.service;

import com.pathfinder.backend.academic.enrolment.entity.StudentSubject;
import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudentEnrolmentService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SubjectRepository subjectRepository;
    private final StudentSubjectRepository studentSubjectRepository;

    public StudentEnrolmentService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            SubjectRepository subjectRepository,
            StudentSubjectRepository studentSubjectRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.subjectRepository = subjectRepository;
        this.studentSubjectRepository = studentSubjectRepository;
    }

    @Transactional(readOnly = true)
    public List<StudentSubject> getEnrolments(String email) {
        StudentProfile profile = requireStudentProfile(email);
        return studentSubjectRepository
                .findAllByStudentProfileIdOrderByEnrolledAtDesc(profile.getId());
    }

    @Transactional
    public StudentSubject setEnrolment(String email, UUID subjectId, boolean active) {
        StudentProfile profile = requireStudentProfile(email);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (active && !subject.isActive()) {
            throw new IllegalArgumentException("This subject is not available for enrolment.");
        }

        StudentSubject enrolment = studentSubjectRepository
                .findByStudentProfileIdAndSubjectId(profile.getId(), subjectId)
                .orElseGet(() -> {
                    if (!active) {
                        throw new ResourceNotFoundException("Enrolment not found.");
                    }
                    return new StudentSubject(profile, subject);
                });
        enrolment.setActive(active);
        return studentSubjectRepository.save(enrolment);
    }

    @Transactional(readOnly = true)
    public List<StudentSubject> getAdminEnrolments(String adminEmail, UUID studentProfileId) {
        requireAdmin(adminEmail);
        requireStudentProfile(studentProfileId);
        return studentSubjectRepository.findAllByStudentProfileIdOrderByEnrolledAtDesc(studentProfileId);
    }

    @Transactional
    public StudentSubject setAdminEnrolment(String adminEmail, UUID studentProfileId,
            UUID subjectId, boolean active) {
        requireAdmin(adminEmail);
        StudentProfile profile = requireStudentProfile(studentProfileId);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (active && !subject.isActive()) {
            throw new IllegalArgumentException("This subject is not available for enrolment.");
        }
        StudentSubject enrolment = studentSubjectRepository
                .findByStudentProfileIdAndSubjectId(studentProfileId, subjectId)
                .orElseGet(() -> {
                    if (!active) {
                        throw new ResourceNotFoundException("Enrolment not found.");
                    }
                    return new StudentSubject(profile, subject);
                });
        enrolment.setActive(active);
        return studentSubjectRepository.save(enrolment);
    }

    private StudentProfile requireStudentProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        if (!"STUDENT".equals(user.getRole())) {
            throw new AccessDeniedException("Student account required.");
        }
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Student profile required."));
    }

    private StudentProfile requireStudentProfile(UUID profileId) {
        StudentProfile profile = studentProfileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (profile.getUser() == null || !"STUDENT".equals(profile.getUser().getRole())) {
            throw new ResourceNotFoundException("Student not found.");
        }
        return profile;
    }

    private void requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
    }
}
