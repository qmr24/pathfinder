package com.pathfinder.backend.academic.attendance.controller;

import com.pathfinder.backend.academic.attendance.service.AttendanceService;
import com.pathfinder.backend.academic.attendance.service.AttendanceService.Mark;
import com.pathfinder.backend.academic.attendance.service.AttendanceService.RosterEntry;
import com.pathfinder.backend.academic.attendance.service.AttendanceService.Session;
import com.pathfinder.backend.academic.attendance.service.AttendanceService.StudentAttendance;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
public class AttendanceController {
    private final AttendanceService service;

    public AttendanceController(AttendanceService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/attendance")
    public List<Session> sessions(Authentication authentication, @RequestParam("subjectId") UUID subjectId) {
        return service.sessions(authentication.getName(), subjectId);
    }

    @PostMapping("/api/admin/attendance")
    @ResponseStatus(HttpStatus.CREATED)
    public Session create(Authentication authentication, @Valid @RequestBody SessionRequest request) {
        return service.create(authentication.getName(), request.subjectId(), request.date(), request.title());
    }

    @GetMapping("/api/admin/attendance/{sessionId}")
    public List<RosterEntry> roster(Authentication authentication, @PathVariable("sessionId") UUID sessionId) {
        return service.roster(authentication.getName(), sessionId);
    }

    @PutMapping("/api/admin/attendance/{sessionId}")
    public List<RosterEntry> save(Authentication authentication, @PathVariable("sessionId") UUID sessionId,
            @Valid @RequestBody RosterRequest request) {
        return service.save(authentication.getName(), sessionId, request.entries());
    }

    @DeleteMapping("/api/admin/attendance/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable("sessionId") UUID sessionId) {
        service.delete(authentication.getName(), sessionId);
    }

    @GetMapping("/api/student/attendance")
    public StudentAttendance own(Authentication authentication) {
        return service.own(authentication.getName());
    }

    public record SessionRequest(@NotNull UUID subjectId, @NotNull LocalDate date,
            @NotBlank @Size(max = 200) String title) {}

    public record RosterRequest(@NotNull @Size(max = 2000) List<@NotNull Mark> entries) {}
}
