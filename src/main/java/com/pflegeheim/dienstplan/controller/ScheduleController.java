package com.pflegeheim.dienstplan.controller;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final ScheduleGenerationService generationService;
    private final EmployeeService employeeService;
    private final ShiftTypeService shiftTypeService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("schedules", scheduleService.findAll());
        return "schedule/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("nextMonthStart", LocalDate.now().plusMonths(1).withDayOfMonth(1));
        model.addAttribute("nextMonthEnd",
            LocalDate.now().plusMonths(1).withDayOfMonth(
                LocalDate.now().plusMonths(1).lengthOfMonth()));
        return "schedule/new";
    }

    @PostMapping("/create")
    public String create(
            @RequestParam String name,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String station,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        Schedule schedule = scheduleService.create(name, startDate, endDate, station,
            authentication.getName());
        redirectAttributes.addFlashAttribute("success", "Dienstplan angelegt.");
        return "redirect:/schedules/" + schedule.getId();
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        Schedule schedule = scheduleService.findById(id);
        model.addAttribute("schedule", schedule);
        model.addAttribute("tableData", scheduleService.buildTable(schedule));
        model.addAttribute("shiftTypes", shiftTypeService.findActive());
        model.addAttribute("employees", employeeService.findActive());
        return "schedule/view";
    }

    @PostMapping("/{id}/generate")
    public String generate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Schedule schedule = generationService.generateSchedule(id);
            long errors = schedule.getViolations().stream()
                .filter(v -> v.getSeverity() == com.pflegeheim.dienstplan.domain.enums.ViolationSeverity.ERROR)
                .count();
            if (errors > 0) {
                redirectAttributes.addFlashAttribute("warning",
                    "Dienstplan berechnet. " + errors + " Probleme gefunden.");
            } else {
                redirectAttributes.addFlashAttribute("success",
                    "Dienstplan wurde erfolgreich berechnet.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                "Fehler bei der Berechnung: " + e.getMessage());
        }
        return "redirect:/schedules/" + id;
    }

    @PostMapping("/{id}/publish")
    public String publish(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        scheduleService.publish(id);
        redirectAttributes.addFlashAttribute("success", "Dienstplan veröffentlicht.");
        return "redirect:/schedules/" + id;
    }

    @PostMapping("/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        scheduleService.archive(id);
        redirectAttributes.addFlashAttribute("success", "Dienstplan archiviert.");
        return "redirect:/schedules";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        scheduleService.delete(id);
        redirectAttributes.addFlashAttribute("success", "Dienstplan gelöscht.");
        return "redirect:/schedules";
    }

    @PostMapping("/{id}/copy")
    public String copy(
            @PathVariable Long id,
            @RequestParam String newName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newStartDate,
            RedirectAttributes redirectAttributes) {
        Schedule copy = scheduleService.copySchedule(id, newName, newStartDate);
        redirectAttributes.addFlashAttribute("success", "Dienstplan kopiert.");
        return "redirect:/schedules/" + copy.getId();
    }

    @PostMapping("/{scheduleId}/assign")
    public String assign(
            @PathVariable Long scheduleId,
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam Long shiftTypeId,
            RedirectAttributes redirectAttributes) {
        Schedule schedule = scheduleService.findById(scheduleId);
        Employee employee = employeeService.findById(employeeId);
        ShiftType shiftType = shiftTypeService.findById(shiftTypeId);
        scheduleService.createOrUpdateAssignment(schedule, employee, date, shiftType);
        redirectAttributes.addFlashAttribute("success", "Dienst zugewiesen.");
        return "redirect:/schedules/" + scheduleId;
    }

    @PostMapping("/assignments/{assignmentId}/delete")
    public String deleteAssignment(
            @PathVariable Long assignmentId,
            @RequestParam Long scheduleId,
            RedirectAttributes redirectAttributes) {
        scheduleService.deleteAssignment(assignmentId);
        redirectAttributes.addFlashAttribute("success", "Zuweisung entfernt.");
        return "redirect:/schedules/" + scheduleId;
    }
}
