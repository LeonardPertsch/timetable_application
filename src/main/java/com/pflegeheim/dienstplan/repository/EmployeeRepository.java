package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    List<Employee> findByActiveTrue();
    List<Employee> findByActiveTrueAndStation(String station);
    List<Employee> findByStation(String station);
}
