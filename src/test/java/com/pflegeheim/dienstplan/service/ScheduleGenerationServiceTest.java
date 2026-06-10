package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.*;
import com.pflegeheim.dienstplan.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class ScheduleGenerationServiceTest {

    @Autowired
    private ScheduleGenerationService generationService;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private ScheduleAssignmentRepository assignmentRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ShiftTypeRepository shiftTypeRepository;

    @Autowired
    private VacationRepository vacationRepository;

    @Autowired
    private SickLeaveRepository sickLeaveRepository;

    @Autowired
    private RuleViolationRepository violationRepository;

    private Schedule testSchedule;
    private Employee emp1, emp2, emp3, emp4, emp5, emp6;
    private ShiftType earlyShift, lateShift, nightShift, vacationShiftType, sickShiftType;

    @BeforeEach
    void setUp() {
        earlyShift = shiftTypeRepository.findByCode("FD")
            .orElseThrow(() -> new IllegalStateException("FD shift not found"));
        lateShift = shiftTypeRepository.findByCode("SD")
            .orElseThrow(() -> new IllegalStateException("SD shift not found"));
        nightShift = shiftTypeRepository.findByCode("ND")
            .orElseThrow(() -> new IllegalStateException("ND shift not found"));
        vacationShiftType = shiftTypeRepository.findByCode("URL")
            .orElseThrow(() -> new IllegalStateException("URL shift not found"));
        sickShiftType = shiftTypeRepository.findByCode("KR")
            .orElseThrow(() -> new IllegalStateException("KR shift not found"));

        // Create isolated test employees on a unique station
        emp1 = createTestEmployee("Test1", "Alpha", QualificationLevel.PFLEGEFACHKRAFT);
        emp2 = createTestEmployee("Test2", "Beta", QualificationLevel.PFLEGEFACHKRAFT);
        emp3 = createTestEmployee("Test3", "Gamma", QualificationLevel.PFLEGEHELFER);
        emp4 = createTestEmployee("Test4", "Delta", QualificationLevel.PFLEGEFACHKRAFT);
        emp5 = createTestEmployee("Test5", "Epsilon", QualificationLevel.PFLEGEHELFER);
        emp6 = createTestEmployee("Test6", "Zeta", QualificationLevel.PFLEGEFACHKRAFT);

        testSchedule = new Schedule();
        testSchedule.setName("Integration-Test");
        testSchedule.setStartDate(LocalDate.of(2025, 9, 1));
        testSchedule.setEndDate(LocalDate.of(2025, 9, 7));
        testSchedule.setStation("TestStation");
        testSchedule.setStatus(ScheduleStatus.DRAFT);
        testSchedule.setCreatedBy("test");
        testSchedule.setCreatedAt(java.time.LocalDateTime.now());
        scheduleRepository.save(testSchedule);
    }

    private Employee createTestEmployee(String first, String last, QualificationLevel qual) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setWeeklyHours(40);
        e.setMaxShiftsPerWeek(5);
        e.setMaxConsecutiveWorkDays(5);
        e.setStation("TestStation");
        e.setQualifications(Set.of(qual));
        e.setActive(true);
        return employeeRepository.save(e);
    }

    @Test
    @DisplayName("Automatische Planung erzeugt Zuweisungen")
    void testGenerationCreatesAssignments() {
        Schedule result = generationService.generateSchedule(testSchedule.getId());
        List<ScheduleAssignment> assignments = assignmentRepository.findBySchedule(result);
        assertThat(assignments).isNotEmpty();
    }

    @Test
    @DisplayName("Kein Arbeitsdienst bei genehmigtem Urlaub")
    void testNoWorkShiftDuringVacation() {
        LocalDate vacStart = LocalDate.of(2025, 9, 3);
        LocalDate vacEnd = LocalDate.of(2025, 9, 5);

        Vacation vacation = new Vacation();
        vacation.setEmployee(emp1);
        vacation.setStartDate(vacStart);
        vacation.setEndDate(vacEnd);
        vacation.setStatus(VacationStatus.APPROVED);
        vacationRepository.save(vacation);

        generationService.generateSchedule(testSchedule.getId());

        List<ScheduleAssignment> assignments = assignmentRepository.findBySchedule(testSchedule);
        for (LocalDate d = vacStart; !d.isAfter(vacEnd); d = d.plusDays(1)) {
            final LocalDate day = d;
            assertThat(assignments)
                .filteredOn(a -> a.getEmployee() != null &&
                                 a.getEmployee().getId().equals(emp1.getId()) &&
                                 a.getAssignmentDate().equals(day) &&
                                 a.getShiftType().isCountsAsWork())
                .as("emp1 should have no work shift on vacation day " + day)
                .isEmpty();
        }
    }

    @Test
    @DisplayName("Kein Arbeitsdienst bei Krankmeldung")
    void testNoWorkShiftDuringSickLeave() {
        LocalDate sickStart = LocalDate.of(2025, 9, 2);
        LocalDate sickEnd = LocalDate.of(2025, 9, 3);

        SickLeave sickLeave = new SickLeave();
        sickLeave.setEmployee(emp2);
        sickLeave.setStartDate(sickStart);
        sickLeave.setEndDate(sickEnd);
        sickLeaveRepository.save(sickLeave);

        generationService.generateSchedule(testSchedule.getId());

        List<ScheduleAssignment> assignments = assignmentRepository.findBySchedule(testSchedule);
        for (LocalDate d = sickStart; !d.isAfter(sickEnd); d = d.plusDays(1)) {
            final LocalDate day = d;
            assertThat(assignments)
                .filteredOn(a -> a.getEmployee() != null &&
                                 a.getEmployee().getId().equals(emp2.getId()) &&
                                 a.getAssignmentDate().equals(day) &&
                                 a.getShiftType().isCountsAsWork())
                .as("emp2 should have no work shift on sick day " + day)
                .isEmpty();
        }
    }

    @Test
    @DisplayName("Keine Frühschicht nach Nachtschicht in generierten Zuweisungen")
    void testNoEarlyAfterNightInGeneratedPlan() {
        generationService.generateSchedule(testSchedule.getId());

        List<ScheduleAssignment> workAssignments = assignmentRepository.findBySchedule(testSchedule)
            .stream()
            .filter(a -> a.getEmployee() != null && a.getShiftType().isCountsAsWork())
            .collect(Collectors.toList());

        Map<Long, List<ScheduleAssignment>> byEmployee = workAssignments.stream()
            .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));

        for (Map.Entry<Long, List<ScheduleAssignment>> entry : byEmployee.entrySet()) {
            List<ScheduleAssignment> sorted = entry.getValue().stream()
                .sorted(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                .collect(Collectors.toList());

            for (int i = 1; i < sorted.size(); i++) {
                ScheduleAssignment prev = sorted.get(i - 1);
                ScheduleAssignment curr = sorted.get(i);

                if (prev.getShiftType().isNightShift() &&
                    curr.getAssignmentDate().equals(prev.getAssignmentDate().plusDays(1)) &&
                    curr.getShiftType().getStartTime() != null &&
                    curr.getShiftType().getStartTime().isBefore(LocalTime.of(10, 0))) {

                    String empName = prev.getEmployee().getFullName();
                    throw new AssertionError(
                        "Frühschicht nach Nachtschicht für " + empName +
                        ": ND am " + prev.getAssignmentDate() +
                        ", FD am " + curr.getAssignmentDate());
                }
            }
        }
    }

    @Test
    @DisplayName("Keine Ruhezeitverletzungen in generierten Zuweisungen")
    void testNoRestTimeViolationsInGeneratedPlan() {
        generationService.generateSchedule(testSchedule.getId());

        List<ScheduleAssignment> workAssignments = assignmentRepository.findBySchedule(testSchedule)
            .stream()
            .filter(a -> a.getEmployee() != null && a.getShiftType().isCountsAsWork())
            .collect(Collectors.toList());

        Map<Long, List<ScheduleAssignment>> byEmployee = workAssignments.stream()
            .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));

        for (Map.Entry<Long, List<ScheduleAssignment>> entry : byEmployee.entrySet()) {
            List<ScheduleAssignment> sorted = entry.getValue().stream()
                .sorted(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                .collect(Collectors.toList());

            for (int i = 1; i < sorted.size(); i++) {
                ScheduleAssignment prev = sorted.get(i - 1);
                ScheduleAssignment curr = sorted.get(i);

                if (prev.getShiftType().getEndTime() == null || curr.getShiftType().getStartTime() == null) continue;

                LocalDate prevEndDate = prev.getShiftType().isNightShift()
                    ? prev.getAssignmentDate().plusDays(1)
                    : prev.getAssignmentDate();

                long days = curr.getAssignmentDate().toEpochDay() - prevEndDate.toEpochDay();
                long minutes = days * 24 * 60 +
                    (curr.getShiftType().getStartTime().toSecondOfDay() -
                     prev.getShiftType().getEndTime().toSecondOfDay()) / 60;

                if (minutes < 11 * 60) {
                    String empName = prev.getEmployee().getFullName();
                    throw new AssertionError(
                        "Ruhezeit " + (minutes / 60) + "h < 11h für " + empName +
                        ": " + prev.getShiftType().getName() + " am " + prev.getAssignmentDate() +
                        " → " + curr.getShiftType().getName() + " am " + curr.getAssignmentDate());
                }
            }
        }
    }
}
