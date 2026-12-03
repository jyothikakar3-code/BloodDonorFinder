package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.service.DonorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DonorService donorService;

    public DashboardController(DonorService donorService) {
        this.donorService = donorService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("hasDonorProfile", donorService.getOwnProfile().isPresent());
        return "dashboard";
    }
}
