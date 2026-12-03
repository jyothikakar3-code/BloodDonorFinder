package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.service.DonationService;
import com.example.blooddonorfinder.service.DonorService;
import com.example.blooddonorfinder.dto.DonationCreateRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DonationController {

    private final DonationService donationService;
    private final DonorService donorService;

    public DonationController(DonationService donationService, DonorService donorService) {
        this.donationService = donationService;
        this.donorService = donorService;
    }

    @GetMapping("/donations")
    public String history(Model model, RedirectAttributes redirectAttributes) {
        if (donorService.getOwnProfile().isEmpty()) {
            redirectAttributes.addFlashAttribute("info", "Create your donor profile before viewing donation history.");
            return "redirect:/donor/profile/create";
        }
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
