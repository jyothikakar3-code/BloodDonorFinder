package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.RegistrationRequest;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registrationForm(Model model) {
        model.addAttribute("registrationRequest", emptyRegistration());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationRequest") RegistrationRequest request,
                           BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "register";
        }
        try {
            registrationService.register(request);
            return "redirect:/login?registered";
        } catch (DuplicateResourceException exception) {
            bindingResult.rejectValue("email", "duplicate", exception.getMessage());
        } catch (InvalidOperationException exception) {
            bindingResult.reject("registration", exception.getMessage());
        }
        return "register";
    }

    private RegistrationRequest emptyRegistration() {
        return new RegistrationRequest("", "", "", "", "");
    }
}
