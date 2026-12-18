
package com.pathfinder.backend.registration.repository;

import com.pathfinder.backend.registration.entity.RegistrationReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RegistrationReviewRepository
        extends JpaRepository<RegistrationReview, UUID> {

    List<RegistrationReview> findByUserIdOrderByReviewedAtDesc(UUID userId);

    List<RegistrationReview> findByDecisionOrderByReviewedAtDesc(String decision);
}
