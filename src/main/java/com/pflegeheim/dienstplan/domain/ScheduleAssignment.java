package com.pflegeheim.dienstplan.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "schedule_assignment",
    uniqueConstraints = @UniqueConstraint(columnNames = {"schedule_id", "employee_id", "assignment_date", "shift_type_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ScheduleAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "shift_type_id", nullable = false)
    private ShiftType shiftType;

    @Column(nullable = false)
    private LocalDate assignmentDate;

    @Column(nullable = false)
    private boolean locked = false;

    @Column(length = 500)
    private String note;
}
