package com.pflegeheim.dienstplan.dto;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.RuleViolation;
import com.pflegeheim.dienstplan.domain.Schedule;
import com.pflegeheim.dienstplan.domain.ScheduleAssignment;
import com.pflegeheim.dienstplan.domain.enums.ViolationSeverity;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Getter
@RequiredArgsConstructor
public class ScheduleTableDto {

    private final Schedule schedule;
    private final List<LocalDate> dates;
    private final List<EmployeeRow> rows;
    private final List<RuleViolation> violations;

    public long getErrorCount() {
        return violations.stream()
            .filter(v -> v.getSeverity() == ViolationSeverity.ERROR)
            .count();
    }

    public long getWarningCount() {
        return violations.stream()
            .filter(v -> v.getSeverity() == ViolationSeverity.WARNING)
            .count();
    }

    @Getter
    @RequiredArgsConstructor
    public static class EmployeeRow {
        private final Employee employee;
        private final Map<LocalDate, List<ScheduleAssignment>> assignmentsByDate;

        public List<ScheduleAssignment> getAssignmentsForDate(LocalDate date) {
            return assignmentsByDate.getOrDefault(date, List.of());
        }
    }
}
