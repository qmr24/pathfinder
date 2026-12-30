package com.pathfinder.backend.academic.subject.repository;

import com.pathfinder.backend.academic.subject.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {

    Optional<Subject> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Subject> findAllByActiveTrueOrderByNameAsc();

    List<Subject> findAllByOrderByNameAsc();
}
