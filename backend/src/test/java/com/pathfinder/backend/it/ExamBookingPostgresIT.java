package com.pathfinder.backend.it;

import com.pathfinder.backend.academic.examination.service.ExamBookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExamBookingPostgresIT extends PostgresIT {

    @Autowired private ExamBookingService bookings;

    private final List<String> examinations = new ArrayList<>();

    @AfterEach
    void removeExaminations() {
        for (String id : examinations) {
            jdbc.update("delete from exam_bookings where examination_id = ?::uuid", id);
            jdbc.update("delete from examinations where id = ?::uuid", id);
        }
        examinations.clear();
    }

    private String examJson(int capacity, String extra) {
        return """
                {"title":"Booking paper","startsAt":"2099-05-01T09:00:00Z","endsAt":"2099-05-01T12:00:00Z",
                 "venue":"Hall","capacity":%d,"maxMarks":100%s}""".formatted(capacity, extra);
    }

    private String publish(MockHttpSession admin, int capacity, String extra) throws Exception {
        String body = send(post("/api/admin/examinations"), admin, examJson(capacity, extra))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(body);
        id.find();
        examinations.add(id.group(1));
        send(put("/api/admin/examinations/" + id.group(1) + "/status"), admin, "{\"status\":\"PUBLISHED\"}")
                .andExpect(status().isOk());
        return id.group(1);
    }

    @Test
    void cancellingAnExaminationKeepsItsBookingsAsCancelled() throws Exception {
        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        String exam = publish(admin, 2, "");
        Student booked = student("Booked");
        MockHttpSession session = login(booked.email(), PASSWORD);
        String booking = "/api/student/examinations/" + exam + "/booking";
        send(post(booking), session, "{}").andExpect(status().isOk());

        String statusUrl = "/api/admin/examinations/" + exam + "/status";
        send(put(statusUrl), admin, "{\"status\":\"CANCELLED\"}").andExpect(status().isOk());

        assertEquals("CANCELLED", jdbc.queryForObject(
                "select status from exam_bookings where examination_id = ?::uuid and student_id = ?",
                String.class, exam, booked.userId()));
        mvc.perform(get("/api/student/examinations").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + exam + "')].status").value("CANCELLED"));
        send(post(booking), session, "{}").andExpect(status().isNotFound());
        send(put(statusUrl), admin, "{\"status\":\"COMPLETED\"}").andExpect(status().isBadRequest());
        send(put(statusUrl), admin, "{\"status\":\"PUBLISHED\"}").andExpect(status().isBadRequest());
    }

    @Test
    void capacityCancellationAndAttendance() throws Exception {
        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        String exam = publish(admin, 1, "");
        Student first = student("First");
        Student second = student("Second");
        MockHttpSession one = login(first.email(), PASSWORD);
        MockHttpSession two = login(second.email(), PASSWORD);
        String booking = "/api/student/examinations/" + exam + "/booking";

        send(post(booking), one, "{}").andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("BOOKED")).andExpect(jsonPath("$.seatsLeft").value(0));
        send(post(booking), one, "{}").andExpect(status().isBadRequest());
        send(post(booking), two, "{}").andExpect(status().isBadRequest());
        send(delete(booking), two, "{}").andExpect(status().isNotFound());
        send(delete(booking), one, "{}").andExpect(status().isOk());
        send(post(booking), two, "{}").andExpect(status().isOk());
        send(post(booking), one, "{}").andExpect(status().isBadRequest());

        send(put("/api/admin/examinations/" + exam), admin, examJson(2, "")).andExpect(status().isOk());
        send(post(booking), one, "{}").andExpect(status().isOk());
        send(put("/api/admin/examinations/" + exam), admin, examJson(1, "")).andExpect(status().isBadRequest());

        mvc.perform(get("/api/admin/examinations/" + exam + "/bookings").session(one))
                .andExpect(status().isForbidden());
        String bookingId = jdbc.queryForObject(
                "select id::text from exam_bookings where examination_id = ?::uuid and student_id = ?",
                String.class, exam, first.userId());
        String mark = "/api/admin/examinations/" + exam + "/bookings/" + bookingId;
        send(put(mark), admin, "{\"status\":\"ATTENDED\"}").andExpect(status().isBadRequest());
        jdbc.update("update examinations set starts_at = now() - interval '1 hour' where id = ?::uuid", exam);
        send(put(mark), admin, "{\"status\":\"ATTENDED\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATTENDED"));
        send(delete(booking), one, "{}").andExpect(status().isNotFound());
        send(delete(booking), two, "{}").andExpect(status().isBadRequest());
        send(post(booking), two, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void bookingRespectsTheWindow() throws Exception {
        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        String exam = publish(admin, 5, ",\"bookingOpensAt\":\"2098-01-01T00:00:00Z\"");
        Student user = student("Early");
        MockHttpSession session = login(user.email(), PASSWORD);
        send(post("/api/student/examinations/" + exam + "/booking"), session, "{}")
                .andExpect(status().isBadRequest());
        send(put("/api/admin/examinations/" + exam), admin, examJson(5,
                ",\"bookingOpensAt\":\"2000-01-01T00:00:00Z\",\"bookingClosesAt\":\"2000-02-01T00:00:00Z\""))
                .andExpect(status().isOk());
        send(post("/api/student/examinations/" + exam + "/booking"), session, "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void theLastSeatCannotBeTakenTwice() throws Exception {
        String exam = publish(login(ADMIN, ADMIN_PASSWORD), 1, "");
        List<Student> students = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            students.add(student("Race" + i));
        }
        List<CompletableFuture<Boolean>> attempts = students.stream().map(user -> CompletableFuture.supplyAsync(() -> {
            try {
                bookings.book(user.email(), UUID.fromString(exam));
                return true;
            } catch (IllegalArgumentException full) {
                return false;
            }
        })).toList();
        assertEquals(1, attempts.stream().map(CompletableFuture::join).filter(Boolean::booleanValue).count());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from exam_bookings where examination_id = ?::uuid", Integer.class, exam));
    }
}
