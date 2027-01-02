
package com.pathfinder.backend.registration.service;

import com.pathfinder.backend.exception.EmailAlreadyRegisteredException;
import com.pathfinder.backend.exception.NicAlreadyRegisteredException;
import com.pathfinder.backend.registration.dto.StudentRegistrationRequest;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;

    public RegistrationService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository) {

        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    @Transactional
    public UUID registerStudent(StudentRegistrationRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(
                    "An account with this email already exists."
            );
        }

        String nic = request.nic().trim().toUpperCase(Locale.ROOT);

        if (studentProfileRepository.existsByNicIgnoreCase(nic)) {
            throw new NicAlreadyRegisteredException(
                    "An account with this NIC number already exists."
            );
        }

        User user = new User(email, "STUDENT", "PENDING");

        User savedUser = userRepository.save(user);

        StudentProfile profile = new StudentProfile(
                savedUser,
                request.firstName().trim(),
                request.lastName().trim(),
                request.phoneNumber(),
                request.dateOfBirth(),
                request.address()
        );

        profile.setNic(nic);
        profile.setSchool(request.school().trim());
        profile.setAlExamYear(request.alExamYear().shortValue());

        studentProfileRepository.save(profile);

        return savedUser.getId();
    }
}
