package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.Schedule;
import com.pflegeheim.dienstplan.domain.ScheduleAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ScheduleAssignmentRepository extends JpaRepository<ScheduleAssignment, Long> {

    List<ScheduleAssignment> findBySchedule(Schedule schedule);

    List<ScheduleAssignment> findByScheduleAndAssignmentDate(Schedule schedule, LocalDate date);

    List<ScheduleAssignment> findByScheduleAndEmployee(Schedule schedule, Employee employee);

    @Query("SELECT a FROM ScheduleAssignment a WHERE a.schedule = :schedule " +
           "AND a.employee = :employee AND a.assignmentDate BETWEEN :start AND :end")
    List<ScheduleAssignment> findByScheduleAndEmployeeAndDateRange(
        @Param("schedule") Schedule schedule,
        @Param("employee") Employee employee,
        @Param("start") LocalDate start,
        @Param("end") LocalDate end);

    Optional<ScheduleAssignment> findByScheduleAndEmployeeAndAssignmentDateAndShiftTypeId(
        Schedule schedule, Employee employee, LocalDate date, Long shiftTypeId);
}
