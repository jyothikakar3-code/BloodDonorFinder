package com.example.blooddonorfinder.controller;

import com.example.blooddonorfinder.dto.ReportCreateRequest;
import com.example.blooddonorfinder.dto.ReportModerationRequest;
import com.example.blooddonorfinder.entity.ReportModerationStatus;
import com.example.blooddonorfinder.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class ReportController {
    private final ReportService reports;
    public ReportController(ReportService reports) { this.reports = reports; }
    @GetMapping("/reports/create") public String form(Model model) { model.addAttribute("reportRequest", new ReportCreateRequest(null, null, "")); return "report/create"; }
    @PostMapping("/reports/create") public String create(@Valid @ModelAttribute("reportRequest") ReportCreateRequest request, BindingResult result) { if (result.hasErrors()) return "report/create"; reports.create(request); return "redirect:/dashboard?reportSubmitted"; }
    @GetMapping("/admin/reports") public String list(Model model) { model.addAttribute("reports", reports.listAll()); model.addAttribute("statuses", ReportModerationStatus.values()); return "admin/reports"; }
    @PostMapping("/admin/reports/{reportId}/moderate") public String moderate(@PathVariable Long reportId, @Valid @ModelAttribute ReportModerationRequest request, BindingResult result) { if (!result.hasErrors()) reports.moderate(reportId, request); return "redirect:/admin/reports"; }
}
