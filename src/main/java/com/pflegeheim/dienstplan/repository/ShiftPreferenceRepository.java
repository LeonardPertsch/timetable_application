package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.ShiftPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ShiftPreferenceRepository extends JpaRepository<ShiftPreference, Long> {
    List<ShiftPreference> findByEmployee(Employee employee);
    List<ShiftPreference> findByEmployeeAndDateBetween(Employee employee, LocalDate start, LocalDate end);
    List<ShiftPreference> findByEmployeeAndDate(Employee employee, LocalDate date);
    List<ShiftPreference> findByDateBetween(LocalDate start, LocalDate end);
}
