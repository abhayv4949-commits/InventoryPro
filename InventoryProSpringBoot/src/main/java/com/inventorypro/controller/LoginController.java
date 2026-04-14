package com.inventorypro.controller;

import com.inventorypro.model.User;
import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class LoginController {

    @Autowired
    private ProductService service;

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(value = "error",  required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            Model model) {
        if (error  != null) model.addAttribute("error",   "Invalid username or password!");
        if (logout != null) model.addAttribute("message", "You have been logged out.");
        return "login";
    }

    @PostMapping("/doLogin")
    public String doLogin(@RequestParam String username,
                          @RequestParam String password,
                          HttpSession session,
                          Model model) {
        var userOpt = service.validateUser(username, password);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            session.setAttribute("username", user.getUsername());
            session.setAttribute("role",     user.getRole());
            session.setMaxInactiveInterval(30 * 60);
            service.logAudit(username, "LOGIN", "Logged in");
            return "redirect:/products";
        }
        model.addAttribute("error", "Invalid username or password!");
        return "login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout=true";
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/products";
    }

}
