package com.pathfinder.backend.it;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttendancePostgresIT extends PostgresIT {

    private final UUID subjectId = UUID.randomUUID();

    @AfterEach
    void removeSubject() {
        jdbc.update("delete from attendance_sessions where subject_id = ?", subjectId);
        jdbc.update("delete from student_subjects where subject_id = ?", subjectId);
        jdbc.update("delete from subjects where id = ?", subjectId);
    }

    private String create(MockHttpSession admin, LocalDate date, String title) throws Exception {
        String body = send(post("/api/admin/attendance"), admin,
                "{\"subjectId\":\"%s\",\"date\":\"%s\",\"title\":\"%s\"}".formatted(subjectId, date, title))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(body);
        id.find();
        return id.group(1);
    }

    private static String register(UUID profile, String state) {
        return "{\"entries\":[{\"studentProfileId\":\"%s\",\"status\":\"%s\"}]}".formatted(profile, state);
    }

    @Test
    void registerIsLimitedToEnrolledStudentsAndEachStudentSeesOnlyTheirOwn() throws Exception {
        jdbc.update("insert into subjects(id, code, name) values (?, ?, 'Attendance subject')",
                subjectId, "AT" + subjectId.toString().substring(0, 6));
        Student enrolled = student("Enrolled");
        Student outsider = student("Outsider");
        jdbc.update("insert into student_subjects(id, student_profile_id, subject_id, is_active, enrolled_at)"
                + " values (gen_random_uuid(), ?, ?, true, now())", enrolled.profileId(), subjectId);
        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        MockHttpSession student = login(enrolled.email(), PASSWORD);
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Colombo"));

        String first = create(admin, today, "Morning");
        String second = create(admin, today.minusDays(1), "Morning");
        String third = create(admin, today.minusDays(2), "Morning");
        send(post("/api/admin/attendance"), admin,
                "{\"subjectId\":\"%s\",\"date\":\"%s\",\"title\":\"Morning\"}".formatted(subjectId, today))
                .andExpect(status().isBadRequest());
        send(post("/api/admin/attendance"), admin,
                "{\"subjectId\":\"%s\",\"date\":\"%s\",\"title\":\"Later\"}".formatted(subjectId, today.plusDays(1)))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/admin/attendance/" + first).session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        send(put("/api/admin/attendance/" + first), admin, register(outsider.profileId(), "PRESENT"))
                .andExpect(status().isBadRequest());
        send(put("/api/admin/attendance/" + first), admin, register(enrolled.profileId(), "SLEEPING"))
                .andExpect(status().isBadRequest());
        send(put("/api/admin/attendance/" + first), admin, register(enrolled.profileId(), "ABSENT"))
                .andExpect(status().isOk());
        send(put("/api/admin/attendance/" + first), admin, register(enrolled.profileId(), "LATE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("LATE"));
        send(put("/api/admin/attendance/" + second), admin, register(enrolled.profileId(), "ABSENT"))
                .andExpect(status().isOk());
        send(put("/api/admin/attendance/" + third), admin, register(enrolled.profileId(), "EXCUSED"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/student/attendance").session(student)).andExpect(status().isOk())
                .andExpect(jsonPath("$.records.length()").value(3))
                .andExpect(jsonPath("$.subjects[0].percentage").value(50));
        mvc.perform(get("/api/student/attendance").session(login(outsider.email(), PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.records.length()").value(0));
        mvc.perform(get("/api/admin/attendance/" + first).session(student)).andExpect(status().isForbidden());
        send(put("/api/admin/attendance/" + first), student, register(enrolled.profileId(), "PRESENT"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/student/attendance")).andExpect(status().isUnauthorized());

        mvc.perform(delete("/api/admin/attendance/" + first).session(admin).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/student/attendance").session(student))
                .andExpect(jsonPath("$.records.length()").value(2));
    }

    @Test
    void newTablesHaveRowLevelSecurity() {
        assertEquals(2, jdbc.queryForObject("select count(*) from pg_class where relname in "
                + "('attendance_sessions','attendance_records') and relrowsecurity and not relforcerowsecurity",
                Integer.class));
    }
}
