package com.pathfinder.backend.academic.enrolment.repository;

import com.pathfinder.backend.academic.enrolment.entity.StudentSubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentSubjectRepository extends JpaRepository<StudentSubject, UUID> {

    List<StudentSubject> findAllByStudentProfileIdAndActiveTrue(UUID studentProfileId);

    List<StudentSubject> findAllByStudentProfileIdOrderByEnrolledAtDesc(UUID studentProfileId);

    List<StudentSubject> findAllBySubjectIdAndActiveTrue(UUID subjectId);

    Optional<StudentSubject> findByStudentProfileIdAndSubjectId(
        UUID studentProfileId,
        UUID subjectId
    );

    boolean existsByStudentProfileIdAndSubjectIdAndActiveTrue(
        UUID studentProfileId,
        UUID subjectId
    );
}
