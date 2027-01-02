package com.pathfinder.backend.academic.results.service;

import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.academic.results.dto.StudentResultsResponse;
import com.pathfinder.backend.academic.results.dto.StudentResultsResponse.TermResult;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StudentResultsService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ExaminationResultRepository examinationResultRepository;

    public StudentResultsService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            ExaminationResultRepository examinationResultRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.examinationResultRepository = examinationResultRepository;
    }

    @Transactional(readOnly = true)
    public StudentResultsResponse getResultsForStudent(String email) {
        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        if (!"STUDENT".equals(student.getRole())) {
            throw new AccessDeniedException("Student account required.");
        }

        if (studentProfileRepository.findByUserId(student.getId()).isEmpty()) {
            throw new AccessDeniedException("Student profile required.");
        }

        List<TermResult> term = examinationResultRepository
                .findAllByStudentIdAndStatusOrderByCreatedAtDesc(student.getId(), "PUBLISHED")
                .stream()
                .map(result -> new TermResult(
                        result.getId(),
                        result.getExamination().getTitle(),
                        result.getMarksObtained(),
                        result.getExamination().getMaxMarks(),
                        result.getGrade()
                ))
                .toList();

        return new StudentResultsResponse(term);
    }
}
