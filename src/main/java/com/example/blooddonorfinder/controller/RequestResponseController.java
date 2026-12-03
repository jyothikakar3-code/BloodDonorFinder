package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.service.BloodRequestService;
import com.example.blooddonorfinder.service.RequestResponseService;
import com.example.blooddonorfinder.service.DonorService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RequestResponseController {

    private final BloodRequestService bloodRequestService;
    private final RequestResponseService responseService;
    private final DonorService donorService;

    public RequestResponseController(BloodRequestService bloodRequestService,
                                     RequestResponseService responseService,
                                     DonorService donorService) {
        this.bloodRequestService = bloodRequestService;
        this.responseService = responseService;
        this.donorService = donorService;
    }

    @GetMapping("/donor/requests")
    public String availableRequests(Model model, RedirectAttributes redirectAttributes) {
        if (donorService.getOwnProfile().isEmpty()) {
            redirectAttributes.addFlashAttribute("info", "Create your donor profile before viewing available requests.");
            return "redirect:/donor/profile/create";
        }
        model.addAttribute("requests", bloodRequestService.findAvailableForCurrentDonor());
        return "response/available-requests";
    }

    @PostMapping("/donor/requests/{requestId}/respond")
    public String respond(@PathVariable Long requestId,
                          @RequestParam(required = false) String message,
                          @RequestParam ResponseStatus decision,
                          RedirectAttributes redirectAttributes) {
        try {
            responseService.respond(requestId, message, decision);
            redirectAttributes.addFlashAttribute("success", "Your response was recorded.");
        } catch (DuplicateResourceException | InvalidOperationException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/donor/requests";
    }

    @GetMapping("/donor/responses")
    public String myResponses(Model model) {
        model.addAttribute("responses", responseService.findForCurrentDonor());
        return "response/list";
    }

    @PostMapping("/donor/responses/{responseId}/withdraw")
    public String withdraw(@PathVariable Long responseId, RedirectAttributes redirectAttributes) {
        try {
            responseService.updateStatus(responseId, new com.example.blooddonorfinder.dto.RequestResponseUpdateRequest(
                ResponseStatus.WITHDRAWN));
            redirectAttributes.addFlashAttribute("success", "Your response was withdrawn.");
        } catch (InvalidOperationException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/donor/responses";
    }
}
