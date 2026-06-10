package com.pflegeheim.dienstplan.controller;

import com.pflegeheim.dienstplan.domain.Employee;
import com.pflegeheim.dienstplan.domain.enums.EmploymentType;
import com.pflegeheim.dienstplan.domain.enums.QualificationLevel;
import com.pflegeheim.dienstplan.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

@Controller
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employees", employeeService.findAll());
        return "employee/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("employee", new Employee());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("qualifications", QualificationLevel.values());
        model.addAttribute("isNew", true);
        return "employee/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("employee", employeeService.findById(id));
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("qualifications", QualificationLevel.values());
        model.addAttribute("isNew", false);
        return "employee/form";
    }

    @PostMapping("/save")
    public String save(
            @ModelAttribute Employee employee,
            @RequestParam(value = "qualifications", required = false) String[] qualificationNames,
            RedirectAttributes redirectAttributes) {
        if (qualificationNames != null) {
            Set<QualificationLevel> quals = Arrays.stream(qualificationNames)
                .map(QualificationLevel::valueOf)
                .collect(Collectors.toSet());
            employee.setQualifications(quals);
        } else {
            employee.setQualifications(new java.util.HashSet<>());
        }
        employeeService.save(employee);
        redirectAttributes.addFlashAttribute("success", "Mitarbeiter gespeichert.");
        return "redirect:/employees";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        employeeService.deactivate(id);
        redirectAttributes.addFlashAttribute("success", "Mitarbeiter deaktiviert.");
        return "redirect:/employees";
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        employeeService.activate(id);
        redirectAttributes.addFlashAttribute("success", "Mitarbeiter aktiviert.");
        return "redirect:/employees";
    }
}
