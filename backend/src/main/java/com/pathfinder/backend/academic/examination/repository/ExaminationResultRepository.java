package com.pathfinder.backend.academic.examination.repository;

import com.pathfinder.backend.academic.examination.entity.ExaminationResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

public interface ExaminationResultRepository
        extends JpaRepository<ExaminationResult, UUID> {

    List<ExaminationResult> findAllByStudentIdAndStatusOrderByCreatedAtDesc(
            UUID studentId,
            String status
    );

    Optional<ExaminationResult> findByExaminationIdAndStudentId(UUID examinationId, UUID studentId);

    List<ExaminationResult> findAllByExaminationId(UUID examinationId);
}
