package com.pathfinder.backend.it;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who sees what: three batches, two subjects, and resources, examinations and assessments. */
class AudiencePostgresIT extends PostgresIT {

    private UUID accounting;
    private UUID business;
    private MockHttpSession admin;
    private Student acc2025;
    private Student acc2026;
    private Student acc2027;
    private Student bus2025;

    @BeforeEach
    void setUp() throws Exception {
        accounting = subject("ITACC");
        business = subject("ITBUS");
        acc2025 = enrolled("AccOld", 2025, accounting);
        acc2026 = enrolled("AccMid", 2026, accounting);
        acc2027 = enrolled("AccNew", 2027, accounting);
        bus2025 = enrolled("BusOld", 2025, business);
        admin = login(ADMIN, ADMIN_PASSWORD);
    }

    /** Runs before the students are removed by the parent class. */
    @AfterEach
    void removeAcademicData() {
        jdbc.update("delete from study_materials where title like 'IT %'");
        jdbc.update("delete from examination_results where examination_id in "
                + "(select id from examinations where title like 'IT %')");
        jdbc.update("delete from exam_bookings where examination_id in "
                + "(select id from examinations where title like 'IT %')");
        jdbc.update("delete from examinations where title like 'IT %'");
        jdbc.update("delete from monthly_marks where assessment_id in "
                + "(select id from monthly_assessments where title like 'IT %')");
        jdbc.update("delete from monthly_assessments where title like 'IT %'");
        jdbc.update("delete from student_subjects where subject_id in (?, ?)", accounting, business);
        jdbc.update("delete from subjects where id in (?, ?)", accounting, business);
    }

    private UUID subject(String code) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into subjects(id, code, name) values (?,?,?)", id, code, code);
        return id;
    }

    private Student enrolled(String name, int batch, UUID subject) {
        Student student = student(name);
        jdbc.update("update student_profiles set al_exam_year = ? where id = ?", batch, student.profileId());
        jdbc.update("insert into student_subjects(id, student_profile_id, subject_id) values (?,?,?)",
                UUID.randomUUID(), student.profileId(), subject);
        return student;
    }

    private static String audience(String audience, UUID subject, Integer batch) {
        return "\"audience\":\"%s\",\"subjectId\":%s,\"batchYear\":%s".formatted(audience,
                subject == null ? "null" : "\"" + subject + "\"", batch);
    }

    private String create(String url, String json) throws Exception {
        String body = send(post(url), admin, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private List<String> titles(Student student, String url) throws Exception {
        String body = mvc.perform(get(url).session(login(student.email(), PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.<List<String>>read(body, "$[*].title").stream()
                .filter(title -> title.startsWith("IT ")).sorted().toList();
    }

    private void resource(String title, String audience) throws Exception {
        create("/api/admin/resources", """
                {"title":"%s","fileName":"a.pdf","filePath":"https://example.com/a.pdf",
                 "fileType":"application/pdf","fileSize":10,"published":true,%s}""".formatted(title, audience));
    }

    private static String exam(String title, String audience) {
        return """
                {"title":"%s","startsAt":"2099-05-01T09:00:00Z","endsAt":"2099-05-01T12:00:00Z",
                 "venue":"Hall","capacity":10,"maxMarks":100,%s}""".formatted(title, audience);
    }

    private String publishedExam(String title, String audience) throws Exception {
        String id = create("/api/admin/examinations", exam(title, audience));
        send(put("/api/admin/examinations/" + id + "/status"), admin, "{\"status\":\"PUBLISHED\"}")
                .andExpect(status().isOk());
        return id;
    }

    @Test
    void resourcesReachOnlyTheirAudience() throws Exception {
        resource("IT everyone", audience("ALL", null, null));
        resource("IT batch 2025", audience("BATCH", null, 2025));
        resource("IT accounting 2025", audience("SUBJECT_BATCH", accounting, 2025));

        String url = "/api/student/resources";
        assertEquals(List.of("IT accounting 2025", "IT batch 2025", "IT everyone"), titles(acc2025, url));
        assertEquals(List.of("IT everyone"), titles(acc2026, url));
        assertEquals(List.of("IT everyone"), titles(acc2027, url));
        assertEquals(List.of("IT batch 2025", "IT everyone"), titles(bus2025, url));

        mvc.perform(get("/api/admin/resources").session(login(acc2026.email(), PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    @Test
    void anIncompleteAudienceIsRejected() throws Exception {
        for (String choice : new String[] {audience("BATCH", null, null),
                audience("SUBJECT_BATCH", null, 2025), audience("NOBODY", null, null)}) {
            send(post("/api/admin/examinations"), admin, exam("IT incomplete", choice))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void examinationsAreVisibleAndBookableOnlyByTheirAudience() throws Exception {
        String id = publishedExam("IT accounting paper", audience("SUBJECT_BATCH", accounting, 2025));
        String url = "/api/student/examinations";
        String booking = url + "/" + id + "/booking";

        assertEquals(List.of("IT accounting paper"), titles(acc2025, url));
        assertEquals(List.of(), titles(acc2026, url));
        assertEquals(List.of(), titles(bus2025, url));

        send(post(booking), login(acc2026.email(), PASSWORD), "{}").andExpect(status().isNotFound());
        send(post(booking), login(bus2025.email(), PASSWORD), "{}").andExpect(status().isNotFound());
        MockHttpSession eligible = login(acc2025.email(), PASSWORD);
        send(post(booking), eligible, "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("BOOKED"));
        send(post(booking), eligible, "{}").andExpect(status().isBadRequest());

        mvc.perform(get("/api/admin/examinations/" + id + "/bookings").session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].studentEmail").value(acc2025.email()));
        mvc.perform(get("/api/admin/examinations/" + id + "/eligible-students").session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        send(put("/api/admin/examinations/" + id), admin,
                exam("IT accounting paper", audience("SUBJECT_BATCH", accounting, 2026)))
                .andExpect(status().isBadRequest());
        assertEquals(2025, jdbc.queryForObject(
                "select target_batch_year from examinations where id = ?::uuid", Integer.class, id));
        send(post("/api/admin/examinations/" + id + "/results"), admin,
                "{\"studentEmail\":\"%s\",\"marksObtained\":10,\"publish\":false}".formatted(acc2026.email()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assessmentsAndMarksFollowTheAudience() throws Exception {
        LocalDate date = LocalDate.now().plusMonths(2);
        String template = """
                {"subjectId":"%s","title":"%s","year":%d,"month":%d,"assessmentNumber":1,"maxMarks":50,
                 "assessmentDate":"%s","audience":"SUBJECT_BATCH","batchYear":%d}""";
        String first = create("/api/admin/assessments", template.formatted(accounting, "IT monthly 2025",
                date.getYear(), date.getMonthValue(), date, 2025));
        // Another batch may have the same number; the same batch may not.
        create("/api/admin/assessments", template.formatted(accounting, "IT monthly 2026",
                date.getYear(), date.getMonthValue(), date, 2026));
        send(post("/api/admin/assessments"), admin, template.formatted(accounting, "IT duplicate",
                date.getYear(), date.getMonthValue(), date, 2025)).andExpect(status().isBadRequest());

        String url = "/api/student/assessments";
        assertEquals(List.of("IT monthly 2025"), titles(acc2025, url));
        assertEquals(List.of("IT monthly 2026"), titles(acc2026, url));
        assertEquals(List.of(), titles(acc2027, url));
        assertEquals(List.of(), titles(bus2025, url));

        String marks = "/api/admin/assessments/" + first + "/marks";
        mvc.perform(get(marks).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        send(put(marks + "/" + acc2026.profileId()), admin, "{\"marksObtained\":10}")
                .andExpect(status().isBadRequest());
        send(put(marks + "/" + acc2025.profileId()), admin, "{\"marksObtained\":40}")
                .andExpect(status().isOk());

        String update = "/api/admin/assessments/" + first;
        send(put(update), admin, "{\"title\":\"IT monthly 2025\",\"maxMarks\":30}")
                .andExpect(status().isBadRequest());
        send(put(update), admin, "{\"title\":\"IT monthly 2025\",\"maxMarks\":50,"
                + "\"audience\":\"SUBJECT_BATCH\",\"batchYear\":2027}").andExpect(status().isBadRequest());
        send(put(update), admin, "{\"title\":\"IT renamed\",\"maxMarks\":60}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.batchYear").value(2025));
    }
}
