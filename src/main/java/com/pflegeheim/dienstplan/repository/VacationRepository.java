package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.Vacation;
import com.pflegeheim.dienstplan.domain.enums.VacationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface VacationRepository extends JpaRepository<Vacation, Long> {
    List<Vacation> findByEmployee(Employee employee);

    @Query("SELECT v FROM Vacation v WHERE v.employee = :employee " +
           "AND v.status = 'APPROVED' AND v.startDate <= :date AND v.endDate >= :date")
    List<Vacation> findApprovedOnDate(@Param("employee") Employee employee, @Param("date") LocalDate date);

    @Query("SELECT v FROM Vacation v WHERE v.status = 'APPROVED' " +
           "AND v.startDate <= :end AND v.endDate >= :start")
    List<Vacation> findApprovedInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Vacation> findByEmployeeAndStatus(Employee employee, VacationStatus status);
}
