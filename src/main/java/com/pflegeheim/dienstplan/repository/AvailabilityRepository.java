package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Availability;
import com.pflegeheim.dienstplan.domain.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByEmployee(Employee employee);
    List<Availability> findByEmployeeAndDateBetween(Employee employee, LocalDate start, LocalDate end);
    Optional<Availability> findByEmployeeAndDate(Employee employee, LocalDate date);
    List<Availability> findByDateBetween(LocalDate start, LocalDate end);
}
