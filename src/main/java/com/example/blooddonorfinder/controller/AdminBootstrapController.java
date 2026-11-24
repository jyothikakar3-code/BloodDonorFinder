package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.AdminBootstrapRequest;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.service.AdminBootstrapService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/** Public endpoint only for the one-time, environment-token-gated bootstrap action. */
@Controller
public class AdminBootstrapController {
    private final AdminBootstrapService bootstrapService;
    public AdminBootstrapController(AdminBootstrapService bootstrapService) { this.bootstrapService = bootstrapService; }
    @GetMapping("/bootstrap-admin")
    public String form(Model model) { model.addAttribute("bootstrapRequest", empty()); return "admin/bootstrap"; }
    @PostMapping("/bootstrap-admin")
    public String bootstrap(@Valid @ModelAttribute("bootstrapRequest") AdminBootstrapRequest request, BindingResult result) {
        if (result.hasErrors()) return "admin/bootstrap";
        try { bootstrapService.bootstrap(request); return "redirect:/login?adminBootstrapped"; }
        catch (DuplicateResourceException ex) { result.rejectValue("email", "duplicate", ex.getMessage()); }
        catch (InvalidOperationException ex) { result.reject("bootstrap", ex.getMessage()); }
        return "admin/bootstrap";
    }
    private AdminBootstrapRequest empty() { return new AdminBootstrapRequest("", "", "", "", "", ""); }
}
