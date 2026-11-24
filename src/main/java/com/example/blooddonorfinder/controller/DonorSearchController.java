package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.DonorSearchRequest;
import com.example.blooddonorfinder.service.DonorSearchService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class DonorSearchController {

    private final DonorSearchService donorSearchService;

    public DonorSearchController(DonorSearchService donorSearchService) {
        this.donorSearchService = donorSearchService;
    }

    @GetMapping("/donors")
    public String search(@Valid @ModelAttribute("criteria") DonorSearchRequest criteria,
                         BindingResult bindingResult, Model model) {
        if (!bindingResult.hasErrors()) {
            model.addAttribute("donors", donorSearchService.search(criteria));
        }
        return "donor/search";
    }
}
