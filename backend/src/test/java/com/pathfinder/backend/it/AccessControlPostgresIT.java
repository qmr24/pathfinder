package com.pathfinder.backend.it;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Booking sits behind the same session, role, CSRF and account checks as the rest. */
class AccessControlPostgresIT extends PostgresIT {

    private final String booking = "/api/student/examinations/" + UUID.randomUUID() + "/booking";

    @Test
    void visitorsAndWrongRolesAreRefused() throws Exception {
        mvc.perform(get("/api/student/examinations")).andExpect(status().isUnauthorized());
        mvc.perform(post(booking).with(csrf())).andExpect(status().isUnauthorized());

        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        mvc.perform(post(booking).session(admin).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/api/student/examinations").session(admin)).andExpect(status().isForbidden());
    }

    @Test
    void changesWithoutACsrfTokenAreRefused() throws Exception {
        MockHttpSession student = login(student("Token").email(), PASSWORD);
        mvc.perform(post(booking).session(student)).andExpect(status().isForbidden());

        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        mvc.perform(post("/api/admin/examinations").session(admin)).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/examinations/" + UUID.randomUUID()).session(admin))
                .andExpect(status().isForbidden());
    }

    @Test
    void removedAttendanceRoutesNoLongerAnswer() throws Exception {
        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        MockHttpSession student = login(student("Former").email(), PASSWORD);
        mvc.perform(get("/api/admin/attendance").session(admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/student/attendance").session(student)).andExpect(status().isNotFound());
    }

    @Test
    void suspendingAStudentEndsTheirAccess() throws Exception {
        Student account = student("Suspended");
        MockHttpSession session = login(account.email(), PASSWORD);
        mvc.perform(get("/api/student/examinations").session(session)).andExpect(status().isOk());

        jdbc.update("update users set account_status = 'SUSPENDED' where id = ?", account.userId());

        mvc.perform(get("/api/student/examinations").session(session)).andExpect(status().isUnauthorized());
        mvc.perform(post(booking).session(session).with(csrf())).andExpect(status().isUnauthorized());
    }
}
