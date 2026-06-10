package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.SickLeave;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SickLeaveRepository extends JpaRepository<SickLeave, Long> {
    List<SickLeave> findByEmployee(Employee employee);

    @Query("SELECT s FROM SickLeave s WHERE s.employee = :employee " +
           "AND s.startDate <= :date AND s.endDate >= :date")
    List<SickLeave> findOnDate(@Param("employee") Employee employee, @Param("date") LocalDate date);

    @Query("SELECT s FROM SickLeave s WHERE s.startDate <= :end AND s.endDate >= :start")
    List<SickLeave> findInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
