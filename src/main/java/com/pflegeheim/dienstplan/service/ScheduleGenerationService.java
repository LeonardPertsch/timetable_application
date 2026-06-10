package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.*;
import com.pflegeheim.dienstplan.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.IsoFields;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ScheduleGenerationService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleAssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftTypeRepository shiftTypeRepository;
    private final VacationRepository vacationRepository;
    private final SickLeaveRepository sickLeaveRepository;
    private final AvailabilityRepository availabilityRepository;
    private final ShiftPreferenceRepository preferenceRepository;
    private final RuleViolationRepository violationRepository;
    private final RuleValidationService ruleValidationService;

    public Schedule generateSchedule(Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new IllegalArgumentException("Dienstplan nicht gefunden: " + scheduleId));

        log.info("Starte automatische Planung fuer: {}", schedule.getName());

        // Clear existing non-locked assignments and violations
        List<ScheduleAssignment> existing = assignmentRepository.findBySchedule(schedule);
        List<ScheduleAssignment> toDelete = existing.stream()
            .filter(a -> !a.isLocked())
            .collect(Collectors.toList());
        assignmentRepository.deleteAll(toDelete);
        violationRepository.deleteBySchedule(schedule);

        List<Employee> employees = employeeRepository.findByActiveTrue();
        if (schedule.getStation() != null && !schedule.getStation().isBlank()) {
            employees = employeeRepository.findByActiveTrueAndStation(schedule.getStation());
        }

        List<ShiftType> workShiftTypes = shiftTypeRepository.findByActiveTrueAndCountsAsWorkTrue();
        ShiftType vacationShiftType = shiftTypeRepository.findByCode("URL").orElse(null);
        ShiftType sickShiftType = shiftTypeRepository.findByCode("KR").orElse(null);

        LocalDate start = schedule.getStartDate();
        LocalDate end = schedule.getEndDate();

        // Preload absences for the period
        List<Vacation> allVacations = vacationRepository.findApprovedInRange(start, end);
        List<SickLeave> allSickLeaves = sickLeaveRepository.findInRange(start, end);
        List<Availability> allAvailabilities = availabilityRepository.findByDateBetween(start, end);
        List<ShiftPreference> allPreferences = preferenceRepository.findByDateBetween(start, end);

        // Build lookup maps
        Map<Long, List<Vacation>> vacationsByEmployee = allVacations.stream()
            .collect(Collectors.groupingBy(v -> v.getEmployee().getId()));
        Map<Long, List<SickLeave>> sickByEmployee = allSickLeaves.stream()
            .collect(Collectors.groupingBy(s -> s.getEmployee().getId()));
        Map<Long, Map<LocalDate, AvailabilityType>> availByEmployee = buildAvailMap(allAvailabilities);
        Map<Long, Map<LocalDate, List<ShiftPreference>>> prefByEmployee = buildPrefMap(allPreferences);

        // Assign vacation and sick leave first
        List<ScheduleAssignment> newAssignments = new ArrayList<>();
        for (Employee emp : employees) {
            List<Vacation> empVacations = vacationsByEmployee.getOrDefault(emp.getId(), List.of());
            List<SickLeave> empSickLeaves = sickByEmployee.getOrDefault(emp.getId(), List.of());

            for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
                if (isOnVacation(emp.getId(), day, empVacations) && vacationShiftType != null) {
                    ScheduleAssignment a = new ScheduleAssignment();
                    a.setSchedule(schedule);
                    a.setEmployee(emp);
                    a.setShiftType(vacationShiftType);
                    a.setAssignmentDate(day);
                    a.setLocked(true);
                    newAssignments.add(a);
                } else if (isOnSickLeave(emp.getId(), day, empSickLeaves) && sickShiftType != null) {
                    ScheduleAssignment a = new ScheduleAssignment();
                    a.setSchedule(schedule);
                    a.setEmployee(emp);
                    a.setShiftType(sickShiftType);
                    a.setAssignmentDate(day);
                    a.setLocked(true);
                    newAssignments.add(a);
                }
            }
        }
        assignmentRepository.saveAll(newAssignments);

        // Build state for tracking assignments as we go
        GenerationContext ctx = new GenerationContext(employees, start, end);
        // Load locked assignments into context
        List<ScheduleAssignment> currentAssignments = assignmentRepository.findBySchedule(schedule);
        for (ScheduleAssignment a : currentAssignments) {
            if (a.getEmployee() != null && a.getShiftType().isCountsAsWork()) {
                ctx.recordAssignment(a.getEmployee().getId(), a.getAssignmentDate(), a.getShiftType());
            }
        }

        List<RuleViolation> violations = new ArrayList<>();

        // Now assign work shifts day by day
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            for (ShiftType shiftType : workShiftTypes) {
                if (shiftType.getDefaultRequiredStaff() <= 0) continue;

                int required = shiftType.getDefaultRequiredStaff();
                List<Employee> eligible = getEligibleEmployees(
                    employees, day, shiftType, ctx, vacationsByEmployee, sickByEmployee, availByEmployee);

                List<ScoredEmployee> scored = scoreEmployees(
                    eligible, day, shiftType, ctx, prefByEmployee);

                int assigned = 0;
                for (ScoredEmployee se : scored) {
                    if (assigned >= required) break;
                    ScheduleAssignment a = new ScheduleAssignment();
                    a.setSchedule(schedule);
                    a.setEmployee(se.employee());
                    a.setShiftType(shiftType);
                    a.setAssignmentDate(day);
                    assignmentRepository.save(a);
                    ctx.recordAssignment(se.employee().getId(), day, shiftType);
                    assigned++;
                }

                if (assigned < required) {
                    String msg = String.format(
                        "%s am %s: Nur %d von %d Stellen besetzt (%s)",
                        shiftType.getName(),
                        formatDate(day),
                        assigned, required,
                        shiftType.getRequiredQualification() != null
                            ? shiftType.getRequiredQualification().getLabel() : "alle Qualifikationen"
                    );
                    violations.add(new RuleViolation(schedule, day, null, shiftType,
                        ViolationType.INSUFFICIENT_STAFF, ViolationSeverity.ERROR, msg));
                }
            }
        }

        // Run post-generation validation
        List<ScheduleAssignment> finalAssignments = assignmentRepository.findBySchedule(schedule);
        violations.addAll(ruleValidationService.validate(schedule, finalAssignments, employees));

        violationRepository.saveAll(violations);

        log.info("Planung abgeschlossen. {} Verstösse gefunden.", violations.size());
        return scheduleRepository.findById(scheduleId).orElseThrow();
    }

    private List<Employee> getEligibleEmployees(
            List<Employee> employees, LocalDate day, ShiftType shiftType,
            GenerationContext ctx,
            Map<Long, List<Vacation>> vacationsByEmployee,
            Map<Long, List<SickLeave>> sickByEmployee,
            Map<Long, Map<LocalDate, AvailabilityType>> availByEmployee) {

        return employees.stream().filter(emp -> {
            Long eid = emp.getId();

            // Already has assignment today for this shift type
            if (ctx.hasAssignment(eid, day, shiftType)) return false;

            // On vacation or sick
            if (isOnVacation(eid, day, vacationsByEmployee.getOrDefault(eid, List.of()))) return false;
            if (isOnSickLeave(eid, day, sickByEmployee.getOrDefault(eid, List.of()))) return false;

            // Marked unavailable
            AvailabilityType avail = availByEmployee.getOrDefault(eid, Map.of()).get(day);
            if (avail == AvailabilityType.UNAVAILABLE) return false;

            // Check qualification
            if (shiftType.getRequiredQualification() != null) {
                if (!emp.getQualifications().contains(shiftType.getRequiredQualification())) return false;
            }

            // Hard rule: max shifts per week
            int weekShifts = ctx.getWeekShifts(eid, day);
            if (weekShifts >= emp.getMaxShiftsPerWeek()) return false;

            // Hard rule: max consecutive days
            int consecutive = ctx.getConsecutiveDays(eid, day);
            if (consecutive >= emp.getMaxConsecutiveWorkDays()) return false;

            // Hard rule: no early shift directly after night shift
            if (isEarlyShift(shiftType)) {
                if (ctx.hadNightShiftOn(eid, day.minusDays(1))) return false;
            }

            // Hard rule: 11h rest time
            ScheduleAssignment lastShift = ctx.getLastWorkAssignment(eid, day);
            if (lastShift != null && lastShift.getAssignmentDate().isBefore(day)) {
                LocalTime lastEnd = lastShift.getShiftType().getEndTime();
                LocalTime thisStart = shiftType.getStartTime();
                if (lastEnd != null && thisStart != null) {
                    // Night shifts end on the next day
                    LocalDate lastEndDate = lastShift.getShiftType().isNightShift()
                        ? lastShift.getAssignmentDate().plusDays(1)
                        : lastShift.getAssignmentDate();
                    long minutesSince = minutesBetween(lastEndDate, lastEnd, day, thisStart);
                    if (minutesSince < 11 * 60) return false;
                }
            }

            return true;
        }).collect(Collectors.toList());
    }

    private List<ScoredEmployee> scoreEmployees(
            List<Employee> eligible, LocalDate day, ShiftType shiftType,
            GenerationContext ctx,
            Map<Long, Map<LocalDate, List<ShiftPreference>>> prefByEmployee) {

        int totalEmployees = Math.max(1, ctx.getEmployeeCount());
        int totalNightAssignments = ctx.getTotalNightAssignments();
        int totalWeekendAssignments = ctx.getTotalWeekendAssignments();
        boolean isWeekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;

        List<ScoredEmployee> scored = new ArrayList<>();
        for (Employee emp : eligible) {
            Long eid = emp.getId();
            int score = 0;

            // Preference bonus/penalty
            List<ShiftPreference> prefs = prefByEmployee
                .getOrDefault(eid, Map.of())
                .getOrDefault(day, List.of());
            for (ShiftPreference pref : prefs) {
                if (pref.getShiftType() == null) {
                    // General day-off wish
                    if (pref.getPreferenceType() == PreferenceType.AVOID) score -= 12;
                    else score += 3;
                } else if (pref.getShiftType().getId().equals(shiftType.getId())) {
                    if (pref.getPreferenceType() == PreferenceType.PREFER) score += 10;
                    else score -= 10;
                }
            }

            // Weekly hours balance
            double workedHours = ctx.getWorkedHours(eid, day);
            double targetPerDay = (double) emp.getWeeklyHours() / 5.0;
            double weekShifts = ctx.getWeekShifts(eid, day);
            if (weekShifts < targetPerDay) score += 4;
            else if (workedHours > emp.getWeeklyHours() * 1.1) score -= 8;

            // Night shift equity
            if (shiftType.isNightShift()) {
                int myNights = ctx.getNightShifts(eid);
                double avgNights = (double) totalNightAssignments / totalEmployees;
                if (myNights < avgNights) score += 5;
                else if (myNights > avgNights + 1) score -= 5;
            }

            // Weekend equity
            if (isWeekend) {
                int myWeekends = ctx.getWeekendShifts(eid);
                double avgWeekends = (double) totalWeekendAssignments / totalEmployees;
                if (myWeekends < avgWeekends) score += 3;
                else if (myWeekends > avgWeekends + 1) score -= 3;
            }

            // Prefer not to create isolated single work days
            boolean workedYesterday = ctx.hasWorkAssignment(eid, day.minusDays(1));
            boolean workedDayBefore = ctx.hasWorkAssignment(eid, day.minusDays(2));
            if (workedYesterday) score += 2; // Prefer to continue a block
            if (!workedYesterday && !workedDayBefore) score -= 1; // Avoid single isolated work day

            // Higher qualification = slight preference for complex shifts
            if (shiftType.getRequiredQualification() != null &&
                emp.getQualifications().contains(shiftType.getRequiredQualification())) {
                score += 2;
            }

            scored.add(new ScoredEmployee(emp, score));
        }

        scored.sort((a, b) -> Integer.compare(b.score(), a.score()));
        return scored;
    }

    private record ScoredEmployee(Employee employee, int score) {}

    private boolean isOnVacation(Long empId, LocalDate date, List<Vacation> vacations) {
        return vacations.stream().anyMatch(v -> v.coversDate(date));
    }

    private boolean isOnSickLeave(Long empId, LocalDate date, List<SickLeave> sickLeaves) {
        return sickLeaves.stream().anyMatch(s -> s.coversDate(date));
    }

    private boolean isEarlyShift(ShiftType shiftType) {
        return shiftType.getStartTime() != null && shiftType.getStartTime().isBefore(LocalTime.of(10, 0));
    }

    private long minutesBetween(LocalDate date1, LocalTime time1, LocalDate date2, LocalTime time2) {
        long days = date2.toEpochDay() - date1.toEpochDay();
        return days * 24 * 60 + (time2.toSecondOfDay() - time1.toSecondOfDay()) / 60;
    }

    private Map<Long, Map<LocalDate, AvailabilityType>> buildAvailMap(List<Availability> avails) {
        Map<Long, Map<LocalDate, AvailabilityType>> result = new HashMap<>();
        for (Availability a : avails) {
            result.computeIfAbsent(a.getEmployee().getId(), k -> new HashMap<>())
                .put(a.getDate(), a.getType());
        }
        return result;
    }

    private Map<Long, Map<LocalDate, List<ShiftPreference>>> buildPrefMap(List<ShiftPreference> prefs) {
        Map<Long, Map<LocalDate, List<ShiftPreference>>> result = new HashMap<>();
        for (ShiftPreference p : prefs) {
            result.computeIfAbsent(p.getEmployee().getId(), k -> new HashMap<>())
                .computeIfAbsent(p.getDate(), k -> new ArrayList<>())
                .add(p);
        }
        return result;
    }

    private String formatDate(LocalDate date) {
        return String.format("%02d.%02d.%d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }

    // Inner class to track state during generation
    static class GenerationContext {
        private final Map<Long, List<ScheduleAssignment>> assignmentsByEmployee = new HashMap<>();
        private final int employeeCount;
        private int totalNightAssignments = 0;
        private int totalWeekendAssignments = 0;

        GenerationContext(List<Employee> employees, LocalDate start, LocalDate end) {
            this.employeeCount = employees.size();
            for (Employee e : employees) {
                assignmentsByEmployee.put(e.getId(), new ArrayList<>());
            }
        }

        void recordAssignment(Long employeeId, LocalDate date, ShiftType shiftType) {
            ScheduleAssignment a = new ScheduleAssignment();
            a.setAssignmentDate(date);
            a.setShiftType(shiftType);
            assignmentsByEmployee.computeIfAbsent(employeeId, k -> new ArrayList<>()).add(a);
            if (shiftType.isNightShift()) totalNightAssignments++;
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) totalWeekendAssignments++;
        }

        boolean hasAssignment(Long employeeId, LocalDate date, ShiftType shiftType) {
            // Prevent assigning ANY second work shift on the same day
            return getAssignments(employeeId).stream()
                .anyMatch(a -> a.getAssignmentDate().equals(date) && a.getShiftType().isCountsAsWork());
        }

        boolean hasWorkAssignment(Long employeeId, LocalDate date) {
            return getAssignments(employeeId).stream()
                .anyMatch(a -> a.getAssignmentDate().equals(date) && a.getShiftType().isCountsAsWork());
        }

        boolean hadNightShiftOn(Long employeeId, LocalDate date) {
            return getAssignments(employeeId).stream()
                .anyMatch(a -> a.getAssignmentDate().equals(date) && a.getShiftType().isNightShift());
        }

        ScheduleAssignment getLastNightShift(Long employeeId, LocalDate before) {
            return getAssignments(employeeId).stream()
                .filter(a -> a.getAssignmentDate().isBefore(before) && a.getShiftType().isNightShift())
                .max(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                .orElse(null);
        }

        ScheduleAssignment getLastWorkAssignment(Long employeeId, LocalDate before) {
            return getAssignments(employeeId).stream()
                .filter(a -> a.getAssignmentDate().isBefore(before) && a.getShiftType().isCountsAsWork())
                .max(Comparator.comparing(ScheduleAssignment::getAssignmentDate))
                .orElse(null);
        }

        int getWeekShifts(Long employeeId, LocalDate date) {
            int week = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
            int year = date.get(IsoFields.WEEK_BASED_YEAR);
            return (int) getAssignments(employeeId).stream()
                .filter(a -> a.getShiftType().isCountsAsWork())
                .filter(a -> a.getAssignmentDate().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) == week &&
                             a.getAssignmentDate().get(IsoFields.WEEK_BASED_YEAR) == year)
                .count();
        }

        int getConsecutiveDays(Long employeeId, LocalDate date) {
            int count = 0;
            LocalDate check = date.minusDays(1);
            while (hasWorkAssignment(employeeId, check)) {
                count++;
                check = check.minusDays(1);
                if (count > 14) break;
            }
            return count;
        }

        double getWorkedHours(Long employeeId, LocalDate currentWeekDate) {
            int week = currentWeekDate.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
            int year = currentWeekDate.get(IsoFields.WEEK_BASED_YEAR);
            return getAssignments(employeeId).stream()
                .filter(a -> a.getShiftType().isCountsAsWork())
                .filter(a -> a.getAssignmentDate().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) == week &&
                             a.getAssignmentDate().get(IsoFields.WEEK_BASED_YEAR) == year)
                .mapToDouble(a -> a.getShiftType().getDurationMinutes() / 60.0)
                .sum();
        }

        int getNightShifts(Long employeeId) {
            return (int) getAssignments(employeeId).stream()
                .filter(a -> a.getShiftType().isNightShift())
                .count();
        }

        int getWeekendShifts(Long employeeId) {
            return (int) getAssignments(employeeId).stream()
                .filter(a -> {
                    DayOfWeek d = a.getAssignmentDate().getDayOfWeek();
                    return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
                }).count();
        }

        int getEmployeeCount() { return employeeCount; }
        int getTotalNightAssignments() { return totalNightAssignments; }
        int getTotalWeekendAssignments() { return totalWeekendAssignments; }

        private List<ScheduleAssignment> getAssignments(Long employeeId) {
            return assignmentsByEmployee.getOrDefault(employeeId, List.of());
        }
    }
}
