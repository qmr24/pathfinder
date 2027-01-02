package com.pathfinder.backend.resource.repository;

import com.pathfinder.backend.resource.entity.StudyMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, UUID> {
    List<StudyMaterial> findAllByPublishedTrueOrderByCreatedAtDesc();
    List<StudyMaterial> findAllByOrderByCreatedAtDesc();
}
