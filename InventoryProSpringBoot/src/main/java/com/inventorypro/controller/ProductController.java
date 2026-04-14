package com.inventorypro.controller;

import com.inventorypro.model.Product;
import com.inventorypro.repository.ProductRepository;
import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@Controller
public class ProductController {
    @Autowired private ProductRepository productRepo;
    @Autowired private ProductService    productService;
    @GetMapping("/products")
    public String products(@RequestParam(value = "search", required = false) String search,
                           HttpSession session, Model model) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        List<Product> products;
        if (search != null && !search.isBlank())
            products = productRepo.findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(search, search);
        else
            products = productRepo.findAll();
        // KPI calculations
        long   totalProducts = productRepo.count();
        long   lowStock      = products.stream()
            .filter(p -> p.getQuantity() <= p.getReorderLevel()).count();
        double totalValue    = productRepo.findAll().stream()
            .mapToDouble(p -> p.getQuantity() * p.getPrice()).sum();
        long   categoryCount = productRepo.findAll().stream()
            .map(Product::getCategory).filter(c -> c != null && !c.isBlank())
            .distinct().count();
        model.addAttribute("products",      products);
        model.addAttribute("totalProducts", totalProducts);
        model.addAttribute("lowStockCount", lowStock);
        model.addAttribute("totalValue",    totalValue);
        model.addAttribute("categoryCount", categoryCount);
        model.addAttribute("searchQuery",   search);
        return "products";
    }

    @GetMapping("/addProduct")
    public String addForm(HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";
        return "addProduct";
    }

    @PostMapping("/addProduct")
    public String addProduct(@RequestParam String name,
                             @RequestParam(defaultValue = "") String category,
                             @RequestParam int quantity,
                             @RequestParam int reorderLevel,
                             @RequestParam double price,
                             HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";

        Product p = new Product();
        p.setName(name.trim());
        p.setCategory(category.trim());
        p.setQuantity(quantity);
        p.setReorderLevel(reorderLevel);
        p.setPrice(price);
        productRepo.save(p);

        productService.logAudit((String) session.getAttribute("username"),
            "ADD", "Added: " + name);
        return "redirect:/products";
    }

    @GetMapping("/editProduct")
    public String editForm(@RequestParam Integer id, HttpSession session, Model model) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";
        productRepo.findById(id).ifPresent(p -> model.addAttribute("product", p));
        return "editProduct";
    }

    @PostMapping("/editProduct")
    public String editProduct(@RequestParam Integer id,
                              @RequestParam String name,
                              @RequestParam(defaultValue = "") String category,
                              @RequestParam int quantity,
                              @RequestParam int reorderLevel,
                              @RequestParam double price,
                              HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";

        productRepo.findById(id).ifPresent(p -> {
            p.setName(name.trim());
            p.setCategory(category.trim());
            p.setQuantity(quantity);
            p.setReorderLevel(reorderLevel);
            p.setPrice(price);
            productRepo.save(p);
            productService.logAudit((String) session.getAttribute("username"),
                "UPDATE", "Updated: " + name);
        });
        return "redirect:/products";
    }

    @PostMapping("/deleteProduct")
    public String deleteProduct(@RequestParam Integer id, HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        if (!"ADMIN".equals(session.getAttribute("role"))) return "redirect:/products";

        productRepo.findById(id).ifPresent(p -> {
            productService.logAudit((String) session.getAttribute("username"),
                "DELETE", "Deleted: " + p.getName());
            productRepo.deleteById(id);
        });
        return "redirect:/products";
    }
}