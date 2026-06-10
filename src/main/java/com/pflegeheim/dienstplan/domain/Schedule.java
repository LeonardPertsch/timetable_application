package com.pflegeheim.dienstplan.domain;

import com.pflegeheim.dienstplan.domain.enums.ScheduleStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "schedule")
@Getter
@Setter
@NoArgsConstructor
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScheduleStatus status = ScheduleStatus.DRAFT;

    @Column(length = 100)
    private String station;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(length = 100)
    private String createdBy;

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ScheduleAssignment> assignments = new ArrayList<>();

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RuleViolation> violations = new ArrayList<>();

    public int getErrorCount() {
        return (int) violations.stream()
            .filter(v -> v.getSeverity() == com.pflegeheim.dienstplan.domain.enums.ViolationSeverity.ERROR)
            .count();
    }

    public int getWarningCount() {
        return (int) violations.stream()
            .filter(v -> v.getSeverity() == com.pflegeheim.dienstplan.domain.enums.ViolationSeverity.WARNING)
            .count();
    }
}
