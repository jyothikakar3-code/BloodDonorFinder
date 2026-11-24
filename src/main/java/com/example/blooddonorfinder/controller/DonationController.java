package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.service.DonationService;
import com.example.blooddonorfinder.dto.DonationCreateRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class DonationController {

    private final DonationService donationService;

    public DonationController(DonationService donationService) {
        this.donationService = donationService;
    }

    @GetMapping("/donations")
    public String history(Model model) {
        model.addAttribute("donations", donationService.historyForCurrentDonor());
        return "donation/history";
    }

    @GetMapping("/staff/donations/record")
    public String recordForm(Model model) {
        model.addAttribute("donationRequest", new DonationCreateRequest(null, null, null, null, 0, ""));
        return "donation/record";
    }

    @PostMapping("/staff/donations/record")
    public String record(@Valid @ModelAttribute("donationRequest") DonationCreateRequest request,
                         org.springframework.validation.BindingResult result) {
        if (result.hasErrors()) return "donation/record";
        donationService.record(request);
        return "redirect:/staff?donationRecorded";
    }
}
