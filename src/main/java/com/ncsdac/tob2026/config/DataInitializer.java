package com.ncsdac.tob2026.config;

import com.ncsdac.tob2026.model.AppUser;
import com.ncsdac.tob2026.model.EventWeek;
import com.ncsdac.tob2026.model.enums.Role;
import com.ncsdac.tob2026.repository.AppUserRepository;
import com.ncsdac.tob2026.repository.EventWeekRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final AppUserRepository userRepository;
    private final EventWeekRepository weekRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsernameIgnoreCase("admin")) {
            AppUser admin = AppUser.builder()
                    .username("admin")
                    .passwordHash(passwordEncoder.encode("Admin@2026"))
                    .fullName("Ministry Administrator")
                    .role(Role.ADMIN)
                    .build();
            userRepository.save(admin);
        }

        if (weekRepository.findFirstByActiveTrueOrderByMondayDateDesc().isEmpty()) {
            LocalDate currentMonday = LocalDate.now()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            weekRepository.save(EventWeek.builder()
                    .title("VBS Program Week (" + currentMonday + ")")
                    .mondayDate(currentMonday)
                    .active(true)
                    .build());
        }
    }
}