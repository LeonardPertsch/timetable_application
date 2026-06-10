package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RuleValidationServiceTest {

    private RuleValidationService ruleValidationService;
    private Schedule schedule;
    private Employee employee;

    @BeforeEach
    void setUp() {
        ruleValidationService = new RuleValidationService();

        schedule = new Schedule();
        schedule.setName("Test-Plan");
        schedule.setStartDate(LocalDate.of(2025, 7, 1));
        schedule.setEndDate(LocalDate.of(2025, 7, 31));

        employee = new Employee();
        employee.setId(1L);
        employee.setFirstName("Max");
        employee.setLastName("Mustermann");
        employee.setWeeklyHours(40);
        employee.setMaxShiftsPerWeek(5);
        employee.setMaxConsecutiveWorkDays(5);
        employee.setQualifications(Set.of(QualificationLevel.PFLEGEFACHKRAFT));
    }

    private ShiftType earlyShift() {
        ShiftType st = new ShiftType();
        st.setId(1L);
        st.setName("Frühdienst");
        st.setCode("FD");
        st.setStartTime(LocalTime.of(6, 0));
        st.setEndTime(LocalTime.of(14, 0));
        st.setCountsAsWork(true);
        st.setNightShift(false);
        return st;
    }

    private ShiftType nightShift() {
        ShiftType st = new ShiftType();
        st.setId(3L);
        st.setName("Nachtdienst");
        st.setCode("ND");
        st.setStartTime(LocalTime.of(22, 0));
        st.setEndTime(LocalTime.of(6, 0));
        st.setCountsAsWork(true);
        st.setNightShift(true);
        return st;
    }

    private ShiftType lateShift() {
        ShiftType st = new ShiftType();
        st.setId(2L);
        st.setName("Spätdienst");
        st.setCode("SD");
        st.setStartTime(LocalTime.of(14, 0));
        st.setEndTime(LocalTime.of(22, 0));
        st.setCountsAsWork(true);
        st.setNightShift(false);
        return st;
    }

    private ScheduleAssignment assignment(Employee emp, LocalDate date, ShiftType shiftType) {
        ScheduleAssignment a = new ScheduleAssignment();
        a.setEmployee(emp);
        a.setAssignmentDate(date);
        a.setShiftType(shiftType);
        a.setSchedule(schedule);
        return a;
    }

    @Test
    @DisplayName("Frühdienst nach Nachtdienst wird erkannt")
    void testEarlyAfterNight() {
        LocalDate day1 = LocalDate.of(2025, 7, 7);
        LocalDate day2 = LocalDate.of(2025, 7, 8);

        List<ScheduleAssignment> assignments = List.of(
            assignment(employee, day1, nightShift()),
            assignment(employee, day2, earlyShift())
        );

        List<RuleViolation> violations = ruleValidationService.validate(schedule, assignments, List.of(employee));

        assertThat(violations).anyMatch(v -> v.getViolationType() == ViolationType.EARLY_AFTER_NIGHT);
    }

    @Test
    @DisplayName("Ausreichende Ruhezeit — kein Fehler")
    void testSufficientRestTime() {
        LocalDate day1 = LocalDate.of(2025, 7, 7);
        LocalDate day2 = LocalDate.of(2025, 7, 8);

        List<ScheduleAssignment> assignments = List.of(
            assignment(employee, day1, earlyShift()),
            assignment(employee, day2, lateShift())
        );

        List<RuleViolation> violations = ruleValidationService.validate(schedule, assignments, List.of(employee));

        assertThat(violations).noneMatch(v -> v.getViolationType() == ViolationType.REST_TIME_VIOLATION);
    }

    @Test
    @DisplayName("Ruhezeit < 11h wird erkannt")
    void testInsufficientRestTime() {
        LocalDate day1 = LocalDate.of(2025, 7, 7);
        LocalDate day2 = LocalDate.of(2025, 7, 8);

        List<ScheduleAssignment> assignments = List.of(
            assignment(employee, day1, lateShift()),
            assignment(employee, day2, earlyShift())
        );

        List<RuleViolation> violations = ruleValidationService.validate(schedule, assignments, List.of(employee));

        assertThat(violations).anyMatch(v -> v.getViolationType() == ViolationType.REST_TIME_VIOLATION);
    }

    @Test
    @DisplayName("Maximale aufeinanderfolgende Arbeitstage werden erkannt")
    void testMaxConsecutiveDays() {
        employee.setMaxConsecutiveWorkDays(3);
        List<ScheduleAssignment> assignments = new ArrayList<>();
        LocalDate base = LocalDate.of(2025, 7, 7);
        for (int i = 0; i < 5; i++) {
            assignments.add(assignment(employee, base.plusDays(i), earlyShift()));
        }

        List<RuleViolation> violations = ruleValidationService.validate(schedule, assignments, List.of(employee));

        assertThat(violations).anyMatch(v -> v.getViolationType() == ViolationType.CONSECUTIVE_DAYS_VIOLATION);
    }

    @Test
    @DisplayName("Maximale Wochendienste werden erkannt")
    void testMaxWeeklyShifts() {
        employee.setMaxShiftsPerWeek(3);
        List<ScheduleAssignment> assignments = new ArrayList<>();
        // Week of July 7, 2025 (Mon)
        LocalDate base = LocalDate.of(2025, 7, 7);
        for (int i = 0; i < 5; i++) {
            assignments.add(assignment(employee, base.plusDays(i), earlyShift()));
        }

        List<RuleViolation> violations = ruleValidationService.validate(schedule, assignments, List.of(employee));

        assertThat(violations).anyMatch(v -> v.getViolationType() == ViolationType.MAX_SHIFTS_WEEK_VIOLATION);
    }

    @Test
    @DisplayName("canAssign — Qualifikation fehlt")
    void testCanAssignQualificationMissing() {
        ShiftType qualifiedShift = earlyShift();
        qualifiedShift.setRequiredQualification(QualificationLevel.STATIONSLEITUNG);

        Employee plainEmployee = new Employee();
        plainEmployee.setId(2L);
        plainEmployee.setFirstName("Anna");
        plainEmployee.setLastName("Pflege");
        plainEmployee.setMaxShiftsPerWeek(5);
        plainEmployee.setMaxConsecutiveWorkDays(5);
        plainEmployee.setQualifications(Set.of(QualificationLevel.PFLEGEHELFER));

        boolean result = ruleValidationService.canAssign(
            plainEmployee, LocalDate.of(2025, 7, 7), qualifiedShift, List.of());

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("canAssign — Qualifikation vorhanden")
    void testCanAssignQualificationOk() {
        ShiftType qualifiedShift = earlyShift();
        qualifiedShift.setRequiredQualification(QualificationLevel.PFLEGEFACHKRAFT);

        boolean result = ruleValidationService.canAssign(
            employee, LocalDate.of(2025, 7, 7), qualifiedShift, List.of());

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("canAssign — Frühdienst nach Nacht wird abgelehnt")
    void testCanAssignEarlyAfterNight() {
        LocalDate yesterday = LocalDate.of(2025, 7, 6);
        LocalDate today = LocalDate.of(2025, 7, 7);

        ScheduleAssignment lastNight = assignment(employee, yesterday, nightShift());
        boolean result = ruleValidationService.canAssign(employee, today, earlyShift(), List.of(lastNight));

        assertThat(result).isFalse();
    }
}
