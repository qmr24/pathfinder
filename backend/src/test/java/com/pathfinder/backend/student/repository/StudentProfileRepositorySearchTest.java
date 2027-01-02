package com.pathfinder.backend.student.repository;

import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:student-search;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class StudentProfileRepositorySearchTest {

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    @Autowired
    private UserRepository userRepository;

    private StudentProfile nimal;
    private StudentProfile nimaliWithNullNic;
    private StudentProfile kamal;

    @BeforeEach
    void setUp() {
        nimal = saveStudent("nimal@example.test", "Nimal", "Perera",
                "123456789V", "ACTIVE");
        nimaliWithNullNic = saveStudent("nimali@example.test", "Nimali", "Silva",
                null, "PENDING");
        kamal = saveStudent("kamal@example.test", "Kamal", "Perera",
                "200012345678", "ACTIVE");
        saveUser("admin@example.test", "ADMIN", "ACTIVE");
    }

    @Test
    void noSearchFiltersReturnsAllStudentProfilesAndExcludesAdmins() {
        assertThat(ids(studentProfileRepository.searchStudents(null, null)))
                .containsExactlyInAnyOrder(nimal.getId(), nimaliWithNullNic.getId(), kamal.getId());
    }

    @Test
    void searchesStudentNamesCaseInsensitively() {
        assertThat(ids(studentProfileRepository.searchStudents("nImAl", null)))
                .containsExactlyInAnyOrder(nimal.getId(), nimaliWithNullNic.getId());
    }

    @Test
    void searchesEmailAddressesCaseInsensitively() {
        assertThat(ids(studentProfileRepository.searchStudents("KAMAL@EXAMPLE.TEST", null)))
                .containsExactly(kamal.getId());
    }

    @Test
    void searchesNicValuesCaseInsensitively() {
        assertThat(ids(studentProfileRepository.searchStudents("123456789v", null)))
                .containsExactly(nimal.getId());
    }

    @Test
    void combinesTextSearchWithStatusFilter() {
        assertThat(ids(studentProfileRepository.searchStudents("perera", "ACTIVE")))
                .containsExactlyInAnyOrder(nimal.getId(), kamal.getId());
    }

    @Test
    void appliesStatusFilterWithoutTextSearch() {
        assertThat(ids(studentProfileRepository.searchStudents(null, "PENDING")))
                .containsExactly(nimaliWithNullNic.getId());
    }

    @Test
    void nullNicDoesNotBreakOtherSearchesOrMatchNicSearch() {
        assertThat(ids(studentProfileRepository.searchStudents("nimali", null)))
                .containsExactly(nimaliWithNullNic.getId());
        assertThat(ids(studentProfileRepository.searchStudents("123456789", null)))
                .containsExactly(nimal.getId());
    }

    private StudentProfile saveStudent(String email, String firstName, String lastName,
            String nic, String status) {
        User user = saveUser(email, "STUDENT", status);
        StudentProfile profile = new StudentProfile(user, firstName, lastName,
                null, null, null);
        profile.setNic(nic);
        return studentProfileRepository.saveAndFlush(profile);
    }

    private User saveUser(String email, String role, String status) {
        return userRepository.saveAndFlush(new User(email, role, status));
    }

    private Set<java.util.UUID> ids(java.util.List<StudentProfile> profiles) {
        return profiles.stream().map(StudentProfile::getId).collect(Collectors.toSet());
    }
}
