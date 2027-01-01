package com.pathfinder.backend.academic.attendance.service;

import com.pathfinder.backend.academic.attendance.entity.AttendanceRecord;
import com.pathfinder.backend.academic.attendance.entity.AttendanceSession;
import com.pathfinder.backend.academic.attendance.repository.AttendanceRecordRepository;
import com.pathfinder.backend.academic.attendance.repository.AttendanceSessionRepository;
import com.pathfinder.backend.academic.enrolment.entity.StudentSubject;
import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AttendanceService {
    private static final ZoneId SCHOOL_ZONE = ZoneId.of("Asia/Colombo");
    private static final Set<String> STATUSES = Set.of("PRESENT", "LATE", "ABSENT", "EXCUSED");

    private final AttendanceSessionRepository sessions;
    private final AttendanceRecordRepository records;
    private final SubjectRepository subjects;
    private final StudentSubjectRepository enrolments;
    private final StudentProfileRepository profiles;
    private final UserRepository users;

    public AttendanceService(AttendanceSessionRepository sessions, AttendanceRecordRepository records,
            SubjectRepository subjects, StudentSubjectRepository enrolments,
            StudentProfileRepository profiles, UserRepository users) {
        this.sessions = sessions;
        this.records = records;
        this.subjects = subjects;
        this.enrolments = enrolments;
        this.profiles = profiles;
        this.users = users;
    }

    public record Session(UUID id, UUID subjectId, LocalDate date, String title, long marked) {}

    public record RosterEntry(UUID studentProfileId, String name, String email, String status) {}

    public record Mark(UUID studentProfileId, String status) {}

    public record SubjectSummary(String code, String name, long present, long late, long absent,
            long excused, Integer percentage) {}

    public record OwnRecord(LocalDate date, String subjectCode, String title, String status) {}

    public record StudentAttendance(List<SubjectSummary> subjects, List<OwnRecord> records) {}

    @Transactional(readOnly = true)
    public List<Session> sessions(String adminEmail, UUID subjectId) {
        requireAdmin(adminEmail);
        return sessions.findAllBySubjectIdOrderBySessionDateDescTitleAsc(subjectId).stream()
                .map(this::view).toList();
    }

    @Transactional
    public Session create(String adminEmail, UUID subjectId, LocalDate date, String title) {
        User admin = requireAdmin(adminEmail);
        Subject subject = subjects.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (date.isAfter(LocalDate.now(SCHOOL_ZONE))) {
            throw new IllegalArgumentException("Attendance cannot be recorded for a future date.");
        }
        String name = title.trim();
        if (sessions.existsBySubjectIdAndSessionDateAndTitle(subjectId, date, name)) {
            throw new IllegalArgumentException("That class is already listed for this date.");
        }
        return view(sessions.save(new AttendanceSession(subject, date, name, admin)));
    }

    @Transactional
    public void delete(String adminEmail, UUID sessionId) {
        requireAdmin(adminEmail);
        sessions.delete(requireSession(sessionId));
    }

    @Transactional(readOnly = true)
    public List<RosterEntry> roster(String adminEmail, UUID sessionId) {
        requireAdmin(adminEmail);
        return roster(requireSession(sessionId));
    }

    @Transactional
    public List<RosterEntry> save(String adminEmail, UUID sessionId, List<Mark> marks) {
        User admin = requireAdmin(adminEmail);
        AttendanceSession session = requireSession(sessionId);
        Set<UUID> allowed = roster(session).stream().map(RosterEntry::studentProfileId)
                .collect(Collectors.toSet());
        Map<UUID, AttendanceRecord> existing = records.findAllBySessionId(sessionId).stream()
                .collect(Collectors.toMap(record -> record.getStudentProfile().getId(), record -> record));
        for (Mark mark : marks) {
            if (!allowed.contains(mark.studentProfileId())) {
                throw new IllegalArgumentException("A student in this list is not enrolled in the subject.");
            }
            if (mark.status() == null || !STATUSES.contains(mark.status())) {
                throw new IllegalArgumentException("Choose present, late, absent or excused.");
            }
            AttendanceRecord record = existing.computeIfAbsent(mark.studentProfileId(),
                    id -> new AttendanceRecord(session, profiles.findById(id).orElseThrow()));
            record.mark(mark.status(), admin);
            records.save(record);
        }
        records.flush();
        return roster(session);
    }

    @Transactional(readOnly = true)
    public StudentAttendance own(String email) {
        User user = users.findByEmail(email)
                .filter(found -> "STUDENT".equals(found.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        StudentProfile profile = profiles.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Student profile required."));
        List<AttendanceRecord> own = records.findAllByStudentProfileId(profile.getId()).stream()
                .sorted(Comparator.comparing((AttendanceRecord r) -> r.getSession().getSessionDate()).reversed())
                .toList();
        Map<String, List<AttendanceRecord>> bySubject = new LinkedHashMap<>();
        own.forEach(record -> bySubject
                .computeIfAbsent(record.getSession().getSubject().getCode(), code -> new java.util.ArrayList<>())
                .add(record));
        List<SubjectSummary> summaries = bySubject.values().stream().map(this::summary)
                .sorted(Comparator.comparing(SubjectSummary::code)).toList();
        return new StudentAttendance(summaries, own.stream()
                .map(record -> new OwnRecord(record.getSession().getSessionDate(),
                        record.getSession().getSubject().getCode(), record.getSession().getTitle(),
                        record.getStatus()))
                .toList());
    }

    /** Late counts as attended; excused classes are left out of the percentage. */
    private SubjectSummary summary(List<AttendanceRecord> list) {
        Subject subject = list.getFirst().getSession().getSubject();
        Map<String, Long> counts = list.stream()
                .collect(Collectors.groupingBy(AttendanceRecord::getStatus, Collectors.counting()));
        long present = counts.getOrDefault("PRESENT", 0L);
        long late = counts.getOrDefault("LATE", 0L);
        long absent = counts.getOrDefault("ABSENT", 0L);
        long counted = present + late + absent;
        Integer percentage = counted == 0 ? null : (int) Math.round(100.0 * (present + late) / counted);
        return new SubjectSummary(subject.getCode(), subject.getName(), present, late, absent,
                counts.getOrDefault("EXCUSED", 0L), percentage);
    }

    /** Active students enrolled in the subject, plus anyone already marked for this class. */
    private List<RosterEntry> roster(AttendanceSession session) {
        Map<UUID, StudentProfile> students = new HashMap<>();
        Map<UUID, String> statuses = new HashMap<>();
        for (StudentSubject enrolment : enrolments.findAllBySubjectIdAndActiveTrue(session.getSubject().getId())) {
            StudentProfile profile = enrolment.getStudentProfile();
            if ("ACTIVE".equals(profile.getUser().getAccountStatus())) {
                students.put(profile.getId(), profile);
            }
        }
        for (AttendanceRecord record : records.findAllBySessionId(session.getId())) {
            students.put(record.getStudentProfile().getId(), record.getStudentProfile());
            statuses.put(record.getStudentProfile().getId(), record.getStatus());
        }
        return students.values().stream()
                .map(profile -> new RosterEntry(profile.getId(),
                        profile.getFirstName() + " " + profile.getLastName(),
                        profile.getUser().getEmail(), statuses.get(profile.getId())))
                .sorted(Comparator.comparing(RosterEntry::name).thenComparing(RosterEntry::email))
                .toList();
    }

    private Session view(AttendanceSession session) {
        return new Session(session.getId(), session.getSubject().getId(), session.getSessionDate(),
                session.getTitle(), records.countBySessionId(session.getId()));
    }

    private AttendanceSession requireSession(UUID id) {
        return sessions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Class not found."));
    }

    private User requireAdmin(String email) {
        return users.findByEmail(email)
                .filter(user -> "ADMIN".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
    }
}
