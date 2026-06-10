package com.pflegeheim.dienstplan.controller;

import com.pflegeheim.dienstplan.domain.ShiftType;
import com.pflegeheim.dienstplan.domain.enums.QualificationLevel;
import com.pflegeheim.dienstplan.service.ShiftTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/shift-types")
@RequiredArgsConstructor
public class ShiftTypeController {

    private final ShiftTypeService shiftTypeService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("shiftTypes", shiftTypeService.findAll());
        return "shifttype/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("shiftType", new ShiftType());
        model.addAttribute("qualifications", QualificationLevel.values());
        model.addAttribute("isNew", true);
        return "shifttype/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("shiftType", shiftTypeService.findById(id));
        model.addAttribute("qualifications", QualificationLevel.values());
        model.addAttribute("isNew", false);
        return "shifttype/form";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute ShiftType shiftType, RedirectAttributes redirectAttributes) {
        shiftTypeService.save(shiftType);
        redirectAttributes.addFlashAttribute("success", "Diensttyp gespeichert.");
        return "redirect:/shift-types";
    }
}
