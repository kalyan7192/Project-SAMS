package com.sams.controller;

import com.sams.dto.HolidayForm;
import com.sams.exception.DuplicateResourceException;
import com.sams.model.Holiday;
import com.sams.service.HolidayService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/holidays")
public class HolidayController {

    private final HolidayService holidayService;

    public HolidayController(HolidayService holidayService) {
        this.holidayService = holidayService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("holidays", holidayService.findAll());
        model.addAttribute("pageTitle", "Academic Holidays");
        return "holidays/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("holidayForm", new HolidayForm());
        model.addAttribute("isEdit", false);
        model.addAttribute("pageTitle", "Add Holiday");
        return "holidays/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("holidayForm") HolidayForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Add Holiday");
            return "holidays/form";
        }
        try {
            holidayService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Holiday added successfully.");
            return "redirect:/holidays";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Add Holiday");
            return "holidays/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable String id, Model model) {
        Holiday h = holidayService.getById(id);
        HolidayForm form = new HolidayForm();
        form.setId(h.getId());
        form.setDate(h.getDate());
        form.setName(h.getName());
        form.setDescription(h.getDescription());
        form.setType(h.getType());

        model.addAttribute("holidayForm", form);
        model.addAttribute("isEdit", true);
        model.addAttribute("pageTitle", "Edit Holiday");
        return "holidays/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("holidayForm") HolidayForm form,
                         BindingResult result,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Edit Holiday");
            return "holidays/form";
        }
        try {
            holidayService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Holiday updated successfully.");
            return "redirect:/holidays";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Edit Holiday");
            return "holidays/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id, RedirectAttributes redirectAttributes) {
        holidayService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Holiday removed.");
        return "redirect:/holidays";
    }
}
