package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.DonorAvailabilityRequest;
import com.example.blooddonorfinder.dto.DonorProfileCreateRequest;
import com.example.blooddonorfinder.dto.DonorProfileResponse;
import com.example.blooddonorfinder.dto.DonorProfileUpdateRequest;
import com.example.blooddonorfinder.service.DonorService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class DonorController {

    private final DonorService donorService;

    public DonorController(DonorService donorService) {
        this.donorService = donorService;
    }

    @GetMapping("/donor/profile")
    public String profile(Model model) {
        return donorService.getOwnProfile()
            .map(profile -> showProfile(model, profile))
            .orElse("redirect:/donor/profile/create");
    }

    @GetMapping("/donor/profile/create")
    public String createForm(Model model) {
        if (donorService.getOwnProfile().isPresent()) {
            return "redirect:/donor/profile";
        }
        model.addAttribute("profileRequest", new DonorProfileCreateRequest(null, ""));
        return "donor/profile-create";
    }

    @PostMapping("/donor/profile/create")
    public String create(@Valid @ModelAttribute("profileRequest") DonorProfileCreateRequest request,
                         BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "donor/profile-create";
        }
        donorService.createProfile(request);
        return "redirect:/donor/profile?created";
    }

    @GetMapping("/donor/profile/edit")
    public String editForm(Model model) {
        DonorProfileResponse profile = requireOwnProfile();
        model.addAttribute("profile", profile);
        model.addAttribute("profileRequest", new DonorProfileUpdateRequest(profile.fullName(), profile.email(),
            profile.phone(), profile.bloodGroup(), profile.city()));
        return "donor/profile-edit";
    }

    @PostMapping("/donor/profile/edit")
    public String update(@Valid @ModelAttribute("profileRequest") DonorProfileUpdateRequest request,
                         BindingResult bindingResult, Model model) {
        DonorProfileResponse profile = requireOwnProfile();
        if (bindingResult.hasErrors()) {
            model.addAttribute("profile", profile);
            return "donor/profile-edit";
        }
        // Email changes require a future re-authentication workflow; retain the session account email here.
        donorService.updateProfile(profile.donorId(), new DonorProfileUpdateRequest(
            request.fullName(), profile.email(), request.phone(), request.bloodGroup(), request.city()));
        return "redirect:/donor/profile?updated";
    }

    @PostMapping("/donor/profile/availability")
    public String changeAvailability(@Valid @ModelAttribute DonorAvailabilityRequest availabilityRequest,
                                     BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "redirect:/donor/profile?availabilityError";
        }
        DonorProfileResponse profile = requireOwnProfile();
        donorService.changeAvailability(profile.donorId(), availabilityRequest);
        return "redirect:/donor/profile?availabilityUpdated";
    }

    private String showProfile(Model model, DonorProfileResponse profile) {
        model.addAttribute("profile", profile);
        model.addAttribute("availabilityRequest", new DonorAvailabilityRequest(profile.availabilityStatus()));
        return "donor/profile";
    }

    private DonorProfileResponse requireOwnProfile() {
        return donorService.getOwnProfile()
            .orElseThrow(() -> new IllegalStateException("Create a donor profile first"));
    }
}
