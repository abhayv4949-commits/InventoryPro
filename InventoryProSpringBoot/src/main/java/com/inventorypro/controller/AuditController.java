package com.inventorypro.controller;

import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/auditlog")
public class AuditController {

    @Autowired
    private ProductService service;

    @GetMapping
    public String list(Model model, HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        model.addAttribute("logs", service.getAllAuditLogs());
        return "auditlog";
    }
}
