package com.pathfinder.backend.academic.examination.repository;

import com.pathfinder.backend.academic.examination.entity.Examination;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

import java.util.List;
import java.util.UUID;

public interface ExaminationRepository extends JpaRepository<Examination, UUID> {
    /** Holds the row until commit, so two students cannot take the last seat. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select exam from Examination exam where exam.id = :id")
    Optional<Examination> findByIdForUpdate(@Param("id") UUID id);

    List<Examination> findAllByOrderByStartsAtDesc();
    List<Examination> findAllByStatusAndEndsAtAfterOrderByStartsAtAsc(
            String status, java.time.OffsetDateTime after);
}
