package com.pflegeheim.dienstplan.domain;

import com.pflegeheim.dienstplan.domain.enums.EmploymentType;
import com.pflegeheim.dienstplan.domain.enums.QualificationLevel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "employee")
@Getter
@Setter
@NoArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(length = 200)
    private String email;

    @Enumerated(EnumType.STRING)
    private EmploymentType employmentType;

    private int weeklyHours = 40;

    private int maxShiftsPerWeek = 5;

    private int maxConsecutiveWorkDays = 5;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 100)
    private String station;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "employee_qualification", joinColumns = @JoinColumn(name = "employee_id"))
    @Column(name = "qualification")
    private Set<QualificationLevel> qualifications = new HashSet<>();

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getInitials() {
        return (firstName != null ? firstName.substring(0, 1) : "") +
               (lastName != null ? lastName.substring(0, 1) : "");
    }
}
