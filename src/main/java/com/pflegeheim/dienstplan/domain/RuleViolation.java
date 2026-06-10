package com.pflegeheim.dienstplan.domain;

import com.pflegeheim.dienstplan.domain.enums.ViolationSeverity;
import com.pflegeheim.dienstplan.domain.enums.ViolationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "rule_violation")
@Getter
@Setter
@NoArgsConstructor
public class RuleViolation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    private LocalDate violationDate;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "shift_type_id")
    private ShiftType shiftType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViolationType violationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViolationSeverity severity;

    @Column(length = 500, nullable = false)
    private String message;

    public RuleViolation(Schedule schedule, LocalDate date, Employee employee, ShiftType shiftType,
                          ViolationType type, ViolationSeverity severity, String message) {
        this.schedule = schedule;
        this.violationDate = date;
        this.employee = employee;
        this.shiftType = shiftType;
        this.violationType = type;
        this.severity = severity;
        this.message = message;
    }
}
