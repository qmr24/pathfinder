package com.pathfinder.backend.academic.results.service;

import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.academic.marks.entity.MonthlyMark;
import com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository;
import com.pathfinder.backend.academic.results.dto.StudentResultsResponse;
import com.pathfinder.backend.academic.results.dto.StudentResultsResponse.MonthlyResult;
import com.pathfinder.backend.academic.results.dto.StudentResultsResponse.TermResult;
import com.pathfinder.backend.student.entity.StudentProfile;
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
    private final MonthlyMarkRepository monthlyMarkRepository;
    private final ExaminationResultRepository examinationResultRepository;

    public StudentResultsService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            MonthlyMarkRepository monthlyMarkRepository,
            ExaminationResultRepository examinationResultRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.monthlyMarkRepository = monthlyMarkRepository;
        this.examinationResultRepository = examinationResultRepository;
    }

    @Transactional(readOnly = true)
    public StudentResultsResponse getResultsForStudent(String email) {
        User student = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        if (!"STUDENT".equals(student.getRole())) {
            throw new AccessDeniedException("Student account required.");
        }

        StudentProfile profile = studentProfileRepository.findByUserId(student.getId())
                .orElseThrow(() -> new AccessDeniedException("Student profile required."));

        List<MonthlyResult> monthly = monthlyMarkRepository
                .findAllByStudentProfileIdAndStatusOrderByCreatedAtDesc(profile.getId(), "PUBLISHED")
                .stream()
                .map(this::toMonthlyResult)
                .toList();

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

        return new StudentResultsResponse(monthly, term);
    }

    private MonthlyResult toMonthlyResult(MonthlyMark mark) {
        return new MonthlyResult(
                mark.getId(),
                mark.getAssessment().getTitle(),
                mark.getAssessment().getSubject().getCode(),
                mark.getAssessment().getSubject().getName(),
                mark.getAssessment().getAssessmentYear(),
                mark.getAssessment().getAssessmentMonth(),
                mark.getAssessment().getAssessmentNumber(),
                mark.getMarksObtained(),
                mark.getAssessment().getMaxMarks(),
                mark.getGrade()
        );
    }
}
