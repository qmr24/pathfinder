package com.pathfinder.backend.student.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Opt-in verification of the student search query against the configured PostgreSQL database.
 * This test only invokes repository SELECT queries and must be enabled explicitly.
 */
@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(readOnly = true)
@EnabledIfSystemProperty(named = "pathfinder.live-postgres-read-only", matches = "true")
class StudentProfileRepositoryPostgresReadOnlyIT {

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Test
    void optionalAndTextSearchPredicatesExecuteAgainstPostgresWithoutWrites() {
        assertThat(studentProfileRepository.searchStudents(null, null)).isNotNull();
        assertThat(studentProfileRepository.searchStudents("stage7c-name-probe-no-match", null))
                .isNotNull();
        assertThat(studentProfileRepository.searchStudents("stage7c@example.invalid", null))
                .isNotNull();
        assertThat(studentProfileRepository.searchStudents("000000000V", null)).isNotNull();
        assertThat(studentProfileRepository.searchStudents("stage7c-combined-no-match", "ACTIVE"))
                .isNotNull();
        assertThat(studentProfileRepository.searchStudents(null, "ACTIVE")).isNotNull();
    }
}
