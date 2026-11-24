package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.RequestStatusChangeRequest;
import com.example.blooddonorfinder.service.HospitalOperationsService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class HospitalStaffController {
    private final HospitalOperationsService operations;
    public HospitalStaffController(HospitalOperationsService operations) { this.operations = operations; }
    @GetMapping("/staff") public String dashboard(Model model) { model.addAttribute("requests", operations.requestsForCurrentStaffHospital()); return "staff/dashboard"; }
    @PostMapping("/staff/requests/{requestId}/status")
    public String changeStatus(@PathVariable Long requestId, @Valid @ModelAttribute RequestStatusChangeRequest request, BindingResult result) {
        if (!result.hasErrors()) operations.changeStatus(requestId, request);
        return "redirect:/staff";
    }
}
