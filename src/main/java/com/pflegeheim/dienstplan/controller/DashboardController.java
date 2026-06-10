package com.pflegeheim.dienstplan.controller;

import com.pflegeheim.dienstplan.domain.enums.ScheduleStatus;
import com.pflegeheim.dienstplan.repository.*;
import com.pflegeheim.dienstplan.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final EmployeeRepository employeeRepository;
    private final ScheduleService scheduleService;
    private final ScheduleRepository scheduleRepository;
    private final VacationRepository vacationRepository;
    private final SickLeaveRepository sickLeaveRepository;

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("activeEmployees", employeeRepository.findByActiveTrue().size());
        model.addAttribute("totalEmployees", employeeRepository.count());
        model.addAttribute("publishedSchedules",
            scheduleRepository.findByStatus(ScheduleStatus.PUBLISHED).size());
        model.addAttribute("draftSchedules",
            scheduleRepository.findByStatus(ScheduleStatus.DRAFT).size());
        model.addAttribute("recentSchedules",
            scheduleRepository.findAllByOrderByStartDateDesc().stream().limit(5).toList());

        LocalDate today = LocalDate.now();
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());
        model.addAttribute("vacationsThisMonth",
            vacationRepository.findApprovedInRange(today, monthEnd).stream()
                .map(v -> v.getEmployee().getFullName())
                .distinct().count());
        model.addAttribute("sickLeaveToday",
            sickLeaveRepository.findInRange(today, today).size());

        return "dashboard/index";
    }
}
