package com.inventorypro.controller;

import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/transactions")
public class TransactionController {

    @Autowired
    private ProductService service;

    @GetMapping
    public String list(Model model, HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        model.addAttribute("transactions", service.getAllTransactions());
        model.addAttribute("products",     service.getAllProducts());
        return "transactions";
    }

    @PostMapping
    public String add(@RequestParam int    productId,
                      @RequestParam String type,
                      @RequestParam int    quantity,
                      @RequestParam(required = false, defaultValue = "") String note,
                      HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        String username = (String) session.getAttribute("username");
        service.addTransaction(productId, type, quantity, username, note);
        service.logAudit(username, "TRANSACTION", type + " " + quantity + " units — " + note);
        return "redirect:/transactions";
    }
}
