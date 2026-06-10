package com.pflegeheim.dienstplan.domain;

import com.pflegeheim.dienstplan.domain.enums.QualificationLevel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Entity
@Table(name = "shift_type")
@Getter
@Setter
@NoArgsConstructor
public class ShiftType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 10)
    private String code;

    private LocalTime startTime;

    private LocalTime endTime;

    @Column(nullable = false)
    private boolean countsAsWork = true;

    @Column(nullable = false)
    private boolean nightShift = false;

    @Column(length = 20)
    private String color = "#607D8B";

    @Enumerated(EnumType.STRING)
    private QualificationLevel requiredQualification;

    private int defaultRequiredStaff = 1;

    @Column(nullable = false)
    private boolean active = true;

    public long getDurationMinutes() {
        if (startTime == null || endTime == null) return 0;
        long mins = java.time.Duration.between(startTime, endTime).toMinutes();
        if (mins < 0) mins += 24 * 60;
        return mins;
    }
}
