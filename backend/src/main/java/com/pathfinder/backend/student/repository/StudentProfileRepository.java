package com.pathfinder.backend.student.repository;

import com.pathfinder.backend.student.entity.StudentProfile;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProfileRepository
        extends JpaRepository<StudentProfile, UUID> {

    @EntityGraph(attributePaths = "user")
    Optional<StudentProfile> findByUserId(UUID userId);

    @EntityGraph(attributePaths = "user")
    @Query("""
            select profile from StudentProfile profile
            join profile.user user
            where user.role = 'STUDENT' and user.accountStatus = 'ACTIVE'
            order by profile.firstName, profile.lastName
            """)
    List<StudentProfile> findAllActiveStudents();

    boolean existsByNicIgnoreCase(String nic);

    boolean existsByUserId(UUID userId);

    @EntityGraph(attributePaths = "user")
    List<StudentProfile> findAllByUser_AccountStatusOrderByCreatedAtAsc(
            String accountStatus
    );

    @EntityGraph(attributePaths = "user")
    @Query("""
            select profile from StudentProfile profile
            join profile.user user
            where user.role = 'STUDENT'
              and (cast(:status as string) is null
                   or user.accountStatus = cast(:status as string))
              and (cast(:query as string) is null
                   or lower(cast(concat(profile.firstName, ' ', profile.lastName) as string))
                       like lower(concat('%', cast(:query as string), '%'))
                   or lower(cast(user.email as string))
                       like lower(concat('%', cast(:query as string), '%'))
                   or lower(coalesce(cast(profile.nic as string), ''))
                       like lower(concat('%', cast(:query as string), '%')))
            order by profile.createdAt desc
            """)
    List<StudentProfile> searchStudents(
            @Param("query") String query,
            @Param("status") String status
    );

    @EntityGraph(attributePaths = "user")
    Optional<StudentProfile> findByIdAndUser_Role(UUID id, String role);

    boolean existsByNicIgnoreCaseAndIdNot(String nic, UUID id);
}
