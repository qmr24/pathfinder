package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AdminExaminationService {
    private final ExaminationRepository examinationRepository;
    private final UserRepository userRepository;

    public AdminExaminationService(ExaminationRepository examinationRepository,
            UserRepository userRepository) {
        this.examinationRepository = examinationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Examination> list(String email) {
        requireAdmin(email);
        return examinationRepository.findAllByOrderByStartsAtDesc();
    }

    @Transactional
    public Examination create(String email, String title, String description,
            OffsetDateTime startsAt, OffsetDateTime endsAt, String venue,
            Integer capacity, Integer maxMarks) {
        User admin = requireAdmin(email);
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        return examinationRepository.save(new Examination(title.trim(), description,
                startsAt, endsAt, venue.trim(), capacity, maxMarks, admin));
    }

    private User requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
        return user;
    }
}
