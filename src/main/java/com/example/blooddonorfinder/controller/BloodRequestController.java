package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.BloodRequestCreateRequest;
import com.example.blooddonorfinder.dto.BloodRequestResponse;
import com.example.blooddonorfinder.dto.BloodRequestUpdateRequest;
import com.example.blooddonorfinder.service.BloodRequestService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class BloodRequestController {

    private final BloodRequestService bloodRequestService;

    public BloodRequestController(BloodRequestService bloodRequestService) {
        this.bloodRequestService = bloodRequestService;
    }

    @GetMapping("/requests")
    public String myRequests(Model model) {
        model.addAttribute("requests", bloodRequestService.findForCurrentUser());
        return "request/list";
    }

    @GetMapping("/requests/create")
    public String createForm(Model model) {
        model.addAttribute("requestForm", new BloodRequestCreateRequest(null, null, 0, null, "", null));
        return "request/create";
    }

    @PostMapping("/requests/create")
    public String create(@Valid @ModelAttribute("requestForm") BloodRequestCreateRequest request,
                         BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "request/create";
        }
        bloodRequestService.create(request);
        return "redirect:/requests?created";
    }

    @GetMapping("/requests/{requestId}/edit")
    public String editForm(@PathVariable Long requestId, Model model) {
        BloodRequestResponse request = bloodRequestService.get(requestId);
        model.addAttribute("request", request);
        model.addAttribute("requestForm", new BloodRequestUpdateRequest(request.hospitalId(), request.bloodGroup(),
            request.unitsRequired(), request.urgency(), request.description(), request.neededBy()));
        return "request/edit";
    }

    @PostMapping("/requests/{requestId}/edit")
    public String update(@PathVariable Long requestId,
                         @Valid @ModelAttribute("requestForm") BloodRequestUpdateRequest request,
                         BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("request", bloodRequestService.get(requestId));
            return "request/edit";
        }
        bloodRequestService.update(requestId, request);
        return "redirect:/requests?updated";
    }

    @PostMapping("/requests/{requestId}/cancel")
    public String cancel(@PathVariable Long requestId) {
        bloodRequestService.cancel(requestId);
        return "redirect:/requests?cancelled";
    }
}
