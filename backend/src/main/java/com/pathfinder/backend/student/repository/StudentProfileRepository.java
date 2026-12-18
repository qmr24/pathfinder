package com.pathfinder.backend.student.repository;

import com.pathfinder.backend.student.entity.StudentProfile;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProfileRepository
        extends JpaRepository<StudentProfile, UUID> {

    Optional<StudentProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    @EntityGraph(attributePaths = "user")
    List<StudentProfile> findAllByUser_AccountStatusOrderByCreatedAtAsc(
            String accountStatus
    );
}
