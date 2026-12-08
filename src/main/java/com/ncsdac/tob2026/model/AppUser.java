package com.ncsdac.tob2026.model;

import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "app_users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id")
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "allowed_age_levels", nullable = false)
    @Builder.Default
    private String allowedAgeLevelsRaw = "";

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    public Set<AgeLevel> getAllowedAgeLevels() {
        if (role == Role.ADMIN) {
            return EnumSet.allOf(AgeLevel.class);
        }
        if (allowedAgeLevelsRaw == null || allowedAgeLevelsRaw.isBlank()) {
            return EnumSet.noneOf(AgeLevel.class);
        }
        return Arrays.stream(allowedAgeLevelsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(AgeLevel::fromLabel)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(AgeLevel.class)));
    }

    public void setAllowedAgeLevels(Collection<AgeLevel> levels) {
        if (levels == null || levels.isEmpty()) {
            this.allowedAgeLevelsRaw = "";
        } else {
            this.allowedAgeLevelsRaw = levels.stream()
                    .map(AgeLevel::getLabel)
                    .distinct()
                    .collect(Collectors.joining(","));
        }
    }
}