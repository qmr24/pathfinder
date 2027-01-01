package com.pathfinder.backend.academic.examination.controller;

import com.pathfinder.backend.academic.examination.service.ExamBookingService;
import com.pathfinder.backend.academic.examination.service.ExamBookingService.Booking;
import com.pathfinder.backend.academic.examination.service.ExamBookingService.StudentExam;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ExamBookingController {
    private final ExamBookingService service;

    public ExamBookingController(ExamBookingService service) {
        this.service = service;
    }

    @GetMapping("/api/student/examinations")
    public List<StudentExam> upcoming(Authentication authentication) {
        return service.forStudent(authentication.getName());
    }

    @PostMapping("/api/student/examinations/{examinationId}/booking")
    public StudentExam book(Authentication authentication, @PathVariable UUID examinationId) {
        return service.book(authentication.getName(), examinationId);
    }

    @DeleteMapping("/api/student/examinations/{examinationId}/booking")
    public StudentExam cancel(Authentication authentication, @PathVariable UUID examinationId) {
        return service.cancel(authentication.getName(), examinationId);
    }

    @GetMapping("/api/admin/examinations/{examinationId}/bookings")
    public List<Booking> list(Authentication authentication, @PathVariable UUID examinationId) {
        return service.forExamination(authentication.getName(), examinationId);
    }

    @PutMapping("/api/admin/examinations/{examinationId}/bookings/{bookingId}")
    public Booking mark(Authentication authentication, @PathVariable UUID examinationId,
            @PathVariable UUID bookingId, @RequestBody BookingStatus request) {
        return service.mark(authentication.getName(), examinationId, bookingId, request.status());
    }

    public record BookingStatus(String status) {}
}
