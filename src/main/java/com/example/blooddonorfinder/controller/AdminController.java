package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.AccountStatusUpdateRequest;
import com.example.blooddonorfinder.dto.HospitalCreateRequest;
import com.example.blooddonorfinder.dto.StaffProvisionRequest;
import com.example.blooddonorfinder.service.HospitalService;
import com.example.blooddonorfinder.service.UserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AdminController {
    private final UserAdministrationService users;
    private final HospitalService hospitals;
    public AdminController(UserAdministrationService users, HospitalService hospitals) { this.users = users; this.hospitals = hospitals; }
    @GetMapping("/admin") public String dashboard() { return "admin/dashboard"; }
    @GetMapping("/admin/users") public String users(Model model) { model.addAttribute("users", users.list()); return "admin/users"; }
    @PostMapping("/admin/users/{userId}/status")
    public String status(@PathVariable Long userId, @Valid @ModelAttribute AccountStatusUpdateRequest request, BindingResult result) {
        if (!result.hasErrors()) users.changeAccountStatus(userId, request);
        return "redirect:/admin/users";
    }
    @GetMapping("/admin/staff")
    public String staff(Model model) { model.addAttribute("staffRequest", new StaffProvisionRequest("", "", "", "", "", null)); model.addAttribute("hospitals", hospitals.list()); return "admin/staff"; }
    @PostMapping("/admin/staff")
    public String staff(@Valid @ModelAttribute("staffRequest") StaffProvisionRequest request, BindingResult result, Model model) {
        if (result.hasErrors()) { model.addAttribute("hospitals", hospitals.list()); return "admin/staff"; }
        users.provisionStaff(request); return "redirect:/admin/users?staffCreated";
    }
    @GetMapping("/admin/hospitals")
    public String hospitals(Model model) { model.addAttribute("hospitalRequest", new HospitalCreateRequest("", "", "", "", "")); model.addAttribute("hospitals", hospitals.list()); return "admin/hospitals"; }
    @PostMapping("/admin/hospitals")
    public String hospital(@Valid @ModelAttribute("hospitalRequest") HospitalCreateRequest request, BindingResult result, Model model) {
        if (result.hasErrors()) { model.addAttribute("hospitals", hospitals.list()); return "admin/hospitals"; }
        hospitals.create(request); return "redirect:/admin/hospitals?created";
    }
}
