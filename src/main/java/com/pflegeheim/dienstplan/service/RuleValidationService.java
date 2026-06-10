package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.ViolationSeverity;
import com.pflegeheim.dienstplan.domain.enums.ViolationType;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RuleValidationService {

    public List<RuleViolation> validate(Schedule schedule, List<ScheduleAssignment> assignments, List<Employee> employees) {
        List<RuleViolation> violations = new ArrayList<>();

        Map<Long, List<ScheduleAssignment>> byEmployee = assignments.stream()
            .filter(a -> a.getEmployee() != null && a.getShiftType().isCountsAsWork())
            .collect(Collectors.groupingBy(a -> a.getEmployee().getId()));

        Map<Long, Employee> employeeMap = employees.stream()
            .collect(Collectors.toMap(Employee::getId, e -> e));

        for (Map.Entry<Long, List<ScheduleAssignment>> entry : byEmployee.entrySet()) {
            Long empId = entry.getKey();
            Employee emp = employeeMap.get(empId);
            if (emp == null) continue;

            List<ScheduleAssignment> empAssignments = entry.getValue().stream()
                .sorted(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                .collect(Collectors.toList());

            // Check consecutive days
            checkConsecutiveDays(schedule, emp, empAssignments, violations);

            // Check rest time and early-after-night
            checkRestTimeAndEarlyAfterNight(schedule, emp, empAssignments, violations);

            // Check weekly shift limits
            checkWeeklyShifts(schedule, emp, empAssignments, violations);
        }

        return violations;
    }

    private void checkConsecutiveDays(Schedule schedule, Employee emp,
            List<ScheduleAssignment> assignments, List<RuleViolation> violations) {
        if (assignments.isEmpty()) return;

        int consecutive = 1;
        for (int i = 1; i < assignments.size(); i++) {
            LocalDate prev = assignments.get(i - 1).getAssignmentDate();
            LocalDate curr = assignments.get(i).getAssignmentDate();

            if (prev.plusDays(1).equals(curr)) {
                consecutive++;
                if (consecutive > emp.getMaxConsecutiveWorkDays()) {
                    String msg = String.format(
                        "%s hat %d aufeinanderfolgende Arbeitstage (Maximum: %d) ab %s",
                        emp.getFullName(), consecutive, emp.getMaxConsecutiveWorkDays(),
                        formatDate(assignments.get(i - consecutive + 1).getAssignmentDate())
                    );
                    violations.add(new RuleViolation(schedule, curr, emp,
                        assignments.get(i).getShiftType(),
                        ViolationType.CONSECUTIVE_DAYS_VIOLATION, ViolationSeverity.ERROR, msg));
                }
            } else {
                consecutive = 1;
            }
        }
    }

    private void checkRestTimeAndEarlyAfterNight(Schedule schedule, Employee emp,
            List<ScheduleAssignment> assignments, List<RuleViolation> violations) {
        for (int i = 1; i < assignments.size(); i++) {
            ScheduleAssignment prev = assignments.get(i - 1);
            ScheduleAssignment curr = assignments.get(i);

            if (prev.getShiftType().getEndTime() == null || curr.getShiftType().getStartTime() == null) continue;
            // Night shifts end on the next calendar day
            LocalDate prevEndDate = prev.getShiftType().isNightShift()
                ? prev.getAssignmentDate().plusDays(1)
                : prev.getAssignmentDate();

            long minutes = minutesBetween(
                prevEndDate, prev.getShiftType().getEndTime(),
                curr.getAssignmentDate(), curr.getShiftType().getStartTime()
            );

            if (minutes < 11 * 60) {
                String msg = String.format(
                    "%s: Ruhezeit von nur %dh zwischen %s und %s (Minimum: 11h)",
                    emp.getFullName(),
                    minutes / 60,
                    prev.getShiftType().getName(),
                    curr.getShiftType().getName()
                );
                violations.add(new RuleViolation(schedule, curr.getAssignmentDate(), emp,
                    curr.getShiftType(),
                    ViolationType.REST_TIME_VIOLATION, ViolationSeverity.ERROR, msg));
            }

            // Early after night — only when FD is on the calendar day directly after the ND
            if (prev.getShiftType().isNightShift() && isEarlyShift(curr.getShiftType())
                    && curr.getAssignmentDate().equals(prev.getAssignmentDate().plusDays(1))) {
                String msg = String.format(
                    "%s hat am %s Frühschicht direkt nach Nachtschicht am %s",
                    emp.getFullName(),
                    formatDate(curr.getAssignmentDate()),
                    formatDate(prev.getAssignmentDate())
                );
                violations.add(new RuleViolation(schedule, curr.getAssignmentDate(), emp,
                    curr.getShiftType(),
                    ViolationType.EARLY_AFTER_NIGHT, ViolationSeverity.ERROR, msg));
            }
        }
    }

    private void checkWeeklyShifts(Schedule schedule, Employee emp,
            List<ScheduleAssignment> assignments, List<RuleViolation> violations) {
        Map<String, Long> shiftsByWeek = assignments.stream()
            .collect(Collectors.groupingBy(
                a -> a.getAssignmentDate().get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) + "-" +
                     a.getAssignmentDate().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                Collectors.counting()
            ));

        for (Map.Entry<String, Long> entry : shiftsByWeek.entrySet()) {
            if (entry.getValue() > emp.getMaxShiftsPerWeek()) {
                String msg = String.format(
                    "%s hat in Woche %s %d Dienste (Maximum: %d)",
                    emp.getFullName(), entry.getKey(), entry.getValue(), emp.getMaxShiftsPerWeek()
                );
                ScheduleAssignment lastInWeek = assignments.stream()
                    .filter(a -> {
                        String key = a.getAssignmentDate().get(java.time.temporal.IsoFields.WEEK_BASED_YEAR) + "-" +
                                     a.getAssignmentDate().get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);
                        return key.equals(entry.getKey());
                    })
                    .max(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                    .orElse(null);

                violations.add(new RuleViolation(schedule,
                    lastInWeek != null ? lastInWeek.getAssignmentDate() : schedule.getStartDate(),
                    emp, null,
                    ViolationType.MAX_SHIFTS_WEEK_VIOLATION, ViolationSeverity.WARNING, msg));
            }
        }
    }

    public boolean canAssign(Employee emp, LocalDate date, ShiftType shiftType,
            List<ScheduleAssignment> existingForEmployee) {
        List<ScheduleAssignment> workAssignments = existingForEmployee.stream()
            .filter(a -> a.getShiftType().isCountsAsWork())
            .sorted(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
            .collect(Collectors.toList());

        // Check qualification
        if (shiftType.getRequiredQualification() != null &&
            !emp.getQualifications().contains(shiftType.getRequiredQualification())) {
            return false;
        }

        // Check early after night
        if (isEarlyShift(shiftType)) {
            Optional<ScheduleAssignment> yesterday = workAssignments.stream()
                .filter(a -> a.getAssignmentDate().equals(date.minusDays(1)))
                .findFirst();
            if (yesterday.isPresent() && yesterday.get().getShiftType().isNightShift()) return false;
        }

        // Check rest time
        Optional<ScheduleAssignment> lastShift = workAssignments.stream()
            .filter(a -> a.getAssignmentDate().isBefore(date))
            .max(Comparator.comparing(ScheduleAssignment::getAssignmentDate));

        if (lastShift.isPresent() && shiftType.getStartTime() != null
                && lastShift.get().getShiftType().getEndTime() != null) {
            long minutes = minutesBetween(
                lastShift.get().getAssignmentDate(),
                lastShift.get().getShiftType().getEndTime(),
                date, shiftType.getStartTime()
            );
            if (minutes < 11 * 60) return false;
        }

        return true;
    }

    private boolean isEarlyShift(ShiftType shiftType) {
        return shiftType.getStartTime() != null && shiftType.getStartTime().isBefore(LocalTime.of(10, 0));
    }

    private long minutesBetween(LocalDate d1, LocalTime t1, LocalDate d2, LocalTime t2) {
        long days = d2.toEpochDay() - d1.toEpochDay();
        return days * 24 * 60 + (t2.toSecondOfDay() - t1.toSecondOfDay()) / 60;
    }

    private String formatDate(LocalDate date) {
        return String.format("%02d.%02d.%d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }
}
