package com.ahmad.secretsdashboard.controller;

import com.ahmad.secretsdashboard.service.SecretService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final SecretService secretService;

    public DashboardController(SecretService secretService) {
        this.secretService = secretService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("secrets", secretService.listSecrets());
        return "dashboard";
    }
}
