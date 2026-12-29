package com.pathfinder.backend.academic.examination.repository;

import com.pathfinder.backend.academic.examination.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExaminationRepository extends JpaRepository<Examination, UUID> {
    List<Examination> findAllByOrderByStartsAtDesc();
    List<Examination> findAllByStatusAndEndsAtAfterOrderByStartsAtAsc(
            String status, java.time.OffsetDateTime after);
}
