package com.ncsdac.tob2026.security;

import com.ncsdac.tob2026.model.enums.Role;
import com.ncsdac.tob2026.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("ageAccessEvaluator")
@RequiredArgsConstructor
public class AgeAccessEvaluator {
    private final StudentRepository studentRepository;

    public boolean canAccessStudent(Authentication authentication, UUID studentId) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return false;
        }
        if (principal.getRole() == Role.ADMIN) {
            return true;
        }
        return studentRepository.findById(studentId)
                .map(student -> principal.getAllowedAgeLevels().contains(student.getAgeLevel()))
                .orElse(false);
    }
}
