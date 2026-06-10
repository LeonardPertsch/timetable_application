package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    @Transactional(readOnly = true)
    public List<Employee> findAll() {
        return employeeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Employee> findActive() {
        return employeeRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Employee findById(Long id) {
        return employeeRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden: " + id));
    }

    public Employee save(Employee employee) {
        return employeeRepository.save(employee);
    }

    public void deactivate(Long id) {
        Employee emp = findById(id);
        emp.setActive(false);
        employeeRepository.save(emp);
    }

    public void activate(Long id) {
        Employee emp = findById(id);
        emp.setActive(true);
        employeeRepository.save(emp);
    }

    public void delete(Long id) {
        employeeRepository.deleteById(id);
    }
}
