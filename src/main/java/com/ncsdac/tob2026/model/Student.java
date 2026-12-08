package com.ncsdac.tob2026.model;

import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.model.enums.TshirtSize;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.*;

@Entity
@Table(name="students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name="student_id")
    public UUID id;

    @Column(name = "child_name", nullable = false, length = 120)
    private String childName;

    @Column(name = "parent_name", nullable = false, length = 120)
    private String parentName;

    @Column(name = "parent_contact", nullable = false, length = 40)
    private String parentContact;

    @Column(name = "is_member", nullable = false)
    private boolean member;

    @Column(name = "church_name", nullable = false, length = 120)
    private String churchName;

    @Column(name = "age_level", nullable = false, length = 10)
    private AgeLevel ageLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "tshirt_size", nullable = false, length = 10)
    private TshirtSize tshirtSize;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

}
