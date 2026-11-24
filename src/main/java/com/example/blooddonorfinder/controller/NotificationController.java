package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.service.CurrentUserService;
import com.example.blooddonorfinder.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;

    public NotificationController(NotificationService notificationService, CurrentUserService currentUserService) {
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/notifications")
    public String notifications(Model model) {
        model.addAttribute("notifications", notificationService.unreadForUser(currentUserService.requireCurrentUser().getId()));
        return "notification/list";
    }

    @PostMapping("/notifications/{notificationId}/read")
    public String markRead(@PathVariable Long notificationId, RedirectAttributes redirectAttributes) {
        try {
            notificationService.markRead(notificationId, currentUserService.requireCurrentUser().getId());
        } catch (ResourceNotFoundException exception) {
            redirectAttributes.addFlashAttribute("error", "That notification is not available.");
        }
        return "redirect:/notifications";
    }
}
