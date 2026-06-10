package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.ScheduleStatus;
import com.pflegeheim.dienstplan.dto.ScheduleTableDto;
import com.pflegeheim.dienstplan.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ScheduleAssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final RuleViolationRepository violationRepository;

    @Transactional(readOnly = true)
    public List<Schedule> findAll() {
        return scheduleRepository.findAllByOrderByStartDateDesc();
    }

    @Transactional(readOnly = true)
    public Schedule findById(Long id) {
        return scheduleRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dienstplan nicht gefunden: " + id));
    }

    public Schedule create(String name, LocalDate startDate, LocalDate endDate, String station, String createdBy) {
        Schedule schedule = new Schedule();
        schedule.setName(name);
        schedule.setStartDate(startDate);
        schedule.setEndDate(endDate);
        schedule.setStation(station);
        schedule.setCreatedBy(createdBy);
        schedule.setCreatedAt(LocalDateTime.now());
        schedule.setStatus(ScheduleStatus.DRAFT);
        return scheduleRepository.save(schedule);
    }

    public Schedule save(Schedule schedule) {
        return scheduleRepository.save(schedule);
    }

    public void delete(Long id) {
        Schedule schedule = findById(id);
        scheduleRepository.delete(schedule);
    }

    public Schedule publish(Long id) {
        Schedule schedule = findById(id);
        schedule.setStatus(ScheduleStatus.PUBLISHED);
        return scheduleRepository.save(schedule);
    }

    public Schedule archive(Long id) {
        Schedule schedule = findById(id);
        schedule.setStatus(ScheduleStatus.ARCHIVED);
        return scheduleRepository.save(schedule);
    }

    public Schedule copySchedule(Long id, String newName, LocalDate newStartDate) {
        Schedule source = findById(id);
        long daysDiff = java.time.temporal.ChronoUnit.DAYS.between(source.getStartDate(), newStartDate);
        LocalDate newEndDate = source.getEndDate().plusDays(daysDiff);

        Schedule copy = new Schedule();
        copy.setName(newName);
        copy.setStartDate(newStartDate);
        copy.setEndDate(newEndDate);
        copy.setStation(source.getStation());
        copy.setStatus(ScheduleStatus.DRAFT);
        copy.setCreatedAt(LocalDateTime.now());
        copy = scheduleRepository.save(copy);

        List<ScheduleAssignment> sourceAssignments = assignmentRepository.findBySchedule(source);
        for (ScheduleAssignment src : sourceAssignments) {
            ScheduleAssignment newA = new ScheduleAssignment();
            newA.setSchedule(copy);
            newA.setEmployee(src.getEmployee());
            newA.setShiftType(src.getShiftType());
            newA.setAssignmentDate(src.getAssignmentDate().plusDays(daysDiff));
            assignmentRepository.save(newA);
        }

        return copy;
    }

    public void updateAssignment(Long assignmentId, Long shiftTypeId, ShiftType shiftType) {
        ScheduleAssignment assignment = assignmentRepository.findById(assignmentId)
            .orElseThrow(() -> new IllegalArgumentException("Zuweisung nicht gefunden: " + assignmentId));
        assignment.setShiftType(shiftType);
        assignmentRepository.save(assignment);
    }

    public void deleteAssignment(Long assignmentId) {
        assignmentRepository.deleteById(assignmentId);
    }

    @Transactional(readOnly = true)
    public ScheduleTableDto buildTable(Schedule schedule) {
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate d = schedule.getStartDate(); !d.isAfter(schedule.getEndDate()); d = d.plusDays(1)) {
            dates.add(d);
        }

        List<Employee> employees;
        if (schedule.getStation() != null && !schedule.getStation().isBlank()) {
            employees = employeeRepository.findByActiveTrueAndStation(schedule.getStation());
        } else {
            employees = employeeRepository.findByActiveTrue();
        }

        List<ScheduleAssignment> assignments = assignmentRepository.findBySchedule(schedule);
        Map<Long, Map<LocalDate, List<ScheduleAssignment>>> assignmentMap = new HashMap<>();
        for (ScheduleAssignment a : assignments) {
            if (a.getEmployee() == null) continue;
            assignmentMap
                .computeIfAbsent(a.getEmployee().getId(), k -> new HashMap<>())
                .computeIfAbsent(a.getAssignmentDate(), k -> new ArrayList<>())
                .add(a);
        }

        List<ScheduleTableDto.EmployeeRow> rows = new ArrayList<>();
        for (Employee emp : employees) {
            Map<LocalDate, List<ScheduleAssignment>> empMap = assignmentMap.getOrDefault(emp.getId(), Map.of());
            rows.add(new ScheduleTableDto.EmployeeRow(emp, empMap));
        }

        return new ScheduleTableDto(schedule, dates, rows,
            violationRepository.findByScheduleOrderByViolationDateAsc(schedule));
    }

    public ScheduleAssignment createOrUpdateAssignment(Schedule schedule, Employee employee,
            LocalDate date, ShiftType shiftType) {
        // Remove existing assignments for employee on that date (non-locked)
        List<ScheduleAssignment> existing = assignmentRepository.findByScheduleAndEmployee(schedule, employee)
            .stream()
            .filter(a -> a.getAssignmentDate().equals(date) && !a.isLocked())
            .collect(Collectors.toList());
        assignmentRepository.deleteAll(existing);

        ScheduleAssignment assignment = new ScheduleAssignment();
        assignment.setSchedule(schedule);
        assignment.setEmployee(employee);
        assignment.setShiftType(shiftType);
        assignment.setAssignmentDate(date);
        return assignmentRepository.save(assignment);
    }
}
