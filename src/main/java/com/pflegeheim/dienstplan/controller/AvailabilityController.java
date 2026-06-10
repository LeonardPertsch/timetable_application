package com.pflegeheim.dienstplan.controller;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.AvailabilityType;
import com.pflegeheim.dienstplan.domain.enums.PreferenceType;
import com.pflegeheim.dienstplan.domain.enums.VacationStatus;
import com.pflegeheim.dienstplan.service.AvailabilityService;
import com.pflegeheim.dienstplan.service.EmployeeService;
import com.pflegeheim.dienstplan.service.ShiftTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/availability")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;
    private final EmployeeService employeeService;
    private final ShiftTypeService shiftTypeService;

    @GetMapping
    public String index(@RequestParam(required = false) Long employeeId, Model model) {
        model.addAttribute("employees", employeeService.findActive());
        model.addAttribute("availabilityTypes", AvailabilityType.values());
        model.addAttribute("vacationStatuses", VacationStatus.values());
        model.addAttribute("preferenceTypes", PreferenceType.values());
        model.addAttribute("shiftTypes", shiftTypeService.findActive());

        if (employeeId != null) {
            Employee emp = employeeService.findById(employeeId);
            model.addAttribute("selectedEmployee", emp);
            model.addAttribute("availabilities", availabilityService.findByEmployee(emp));
            model.addAttribute("vacations", availabilityService.findVacationsByEmployee(emp));
            model.addAttribute("sickLeaves", availabilityService.findSickLeavesByEmployee(emp));
            model.addAttribute("preferences", availabilityService.findPreferencesByEmployee(emp));
        }
        return "availability/index";
    }

    @PostMapping("/vacation/save")
    public String saveVacation(
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam VacationStatus status,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        Employee emp = employeeService.findById(employeeId);
        Vacation vacation = new Vacation();
        vacation.setEmployee(emp);
        vacation.setStartDate(startDate);
        vacation.setEndDate(endDate);
        vacation.setStatus(status);
        vacation.setNote(note);
        availabilityService.saveVacation(vacation);
        redirectAttributes.addFlashAttribute("success", "Urlaub gespeichert.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/vacation/{id}/delete")
    public String deleteVacation(@PathVariable Long id, @RequestParam Long employeeId,
            RedirectAttributes redirectAttributes) {
        availabilityService.deleteVacation(id);
        redirectAttributes.addFlashAttribute("success", "Urlaub gelöscht.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/sick/save")
    public String saveSickLeave(
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        Employee emp = employeeService.findById(employeeId);
        SickLeave sl = new SickLeave();
        sl.setEmployee(emp);
        sl.setStartDate(startDate);
        sl.setEndDate(endDate);
        sl.setNote(note);
        availabilityService.saveSickLeave(sl);
        redirectAttributes.addFlashAttribute("success", "Krankmeldung gespeichert.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/sick/{id}/delete")
    public String deleteSickLeave(@PathVariable Long id, @RequestParam Long employeeId,
            RedirectAttributes redirectAttributes) {
        availabilityService.deleteSickLeave(id);
        redirectAttributes.addFlashAttribute("success", "Krankmeldung gelöscht.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/avail/save")
    public String saveAvailability(
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam AvailabilityType type,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        Employee emp = employeeService.findById(employeeId);
        availabilityService.setAvailability(emp, date, type, note);
        redirectAttributes.addFlashAttribute("success", "Verfügbarkeit gespeichert.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/avail/{id}/delete")
    public String deleteAvailability(@PathVariable Long id, @RequestParam Long employeeId,
            RedirectAttributes redirectAttributes) {
        availabilityService.deleteAvailability(id);
        redirectAttributes.addFlashAttribute("success", "Verfügbarkeit gelöscht.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/preference/save")
    public String savePreference(
            @RequestParam Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long shiftTypeId,
            @RequestParam PreferenceType preferenceType,
            @RequestParam(required = false) String note,
            RedirectAttributes redirectAttributes) {
        Employee emp = employeeService.findById(employeeId);
        ShiftPreference pref = new ShiftPreference();
        pref.setEmployee(emp);
        pref.setDate(date);
        pref.setPreferenceType(preferenceType);
        pref.setNote(note);
        if (shiftTypeId != null) {
            pref.setShiftType(shiftTypeService.findById(shiftTypeId));
        }
        availabilityService.savePreference(pref);
        redirectAttributes.addFlashAttribute("success", "Wunsch gespeichert.");
        return "redirect:/availability?employeeId=" + employeeId;
    }

    @PostMapping("/preference/{id}/delete")
    public String deletePreference(@PathVariable Long id, @RequestParam Long employeeId,
            RedirectAttributes redirectAttributes) {
        availabilityService.deletePreference(id);
        redirectAttributes.addFlashAttribute("success", "Wunsch gelöscht.");
        return "redirect:/availability?employeeId=" + employeeId;
    }
}
