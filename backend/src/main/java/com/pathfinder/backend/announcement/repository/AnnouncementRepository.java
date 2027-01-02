package com.pathfinder.backend.announcement.repository;

import com.pathfinder.backend.announcement.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    List<Announcement> findAllByOrderByCreatedAtDesc();

    @Query("select a from Announcement a where a.published = true " +
            "and (a.expiresAt is null or a.expiresAt > :now) " +
            "order by a.publishedAt desc")
    List<Announcement> findVisibleToStudents(@Param("now") OffsetDateTime now);
}
