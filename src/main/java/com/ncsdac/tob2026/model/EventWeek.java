package com.ncsdac.tob2026.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "event_weeks")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EventWeek {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "week_id")
    private UUID id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(name = "monday_date", nullable = false, unique = true)
    private LocalDate mondayDate;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}