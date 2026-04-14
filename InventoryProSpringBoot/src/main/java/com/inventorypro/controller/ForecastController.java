package com.inventorypro.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventorypro.model.Product;
import com.inventorypro.repository.ProductRepository;
import com.inventorypro.repository.TransactionRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/forecast")
public class ForecastController {

    private static final String ML_URL = "http://localhost:5000";

    @Autowired private ProductRepository     productRepo;
    @Autowired private TransactionRepository transactionRepo;
    @Autowired private ObjectMapper          mapper;

    @GetMapping
    public String page(HttpSession session, Model model) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        model.addAttribute("products", productRepo.findAll());
        return "forecast";
    }

    /** POST /forecast/product — single product forecast */
    @PostMapping("/product")
    @ResponseBody
    public Map<String, Object> forecastProduct(@RequestBody Map<String, Object> body,
                                               HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");

        Long productId = Long.valueOf(body.get("productId").toString());
        Optional<Product> productOpt = productRepo.findById(productId.intValue());
        if (productOpt.isEmpty()) return Map.of("error", "Product not found");

        Product p = productOpt.get();

        // Build transaction history for this product
        List<Map<String, Object>> history = buildProductHistory(productId);

        // Try Flask ML service
        try {
            String reqBody = mapper.writeValueAsString(Map.of(
                "product_id",   productId,
                "product_name", p.getName(),
                "quantity",     p.getQuantity(),
                "reorder_level",p.getReorderLevel(),
                "history",      history
            ));
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ML_URL + "/forecast/product"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(reqBody)).build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> mlResult = mapper.readValue(resp.body(), Map.class);
            return mlResult;

        } catch (Exception e) {
            // Fallback: simple linear extrapolation based on transaction history
            double totalOut = history.stream()
                .filter(h -> "STOCK_OUT".equals(h.get("type")))
                .mapToDouble(h -> ((Number) h.getOrDefault("quantity", 0)).doubleValue())
                .sum();
            int weeks = Math.max(history.size() / 7, 1);
            double avgWeekly = totalOut / weeks;
            double forecast7 = avgWeekly;

            List<String> dates = new ArrayList<>();
            List<Double>  preds = new ArrayList<>();
            java.time.LocalDate today = java.time.LocalDate.now();
            for (int i = 1; i <= 7; i++) {
                dates.add(today.plusDays(i).toString());
                preds.add(avgWeekly / 7.0);
            }

            return Map.of(
                "product_name",     p.getName(),
                "forecast_7day",    forecast7,
                "avg_weekly_sales", avgWeekly,
                "dates",            dates,
                "predicted",        preds,
                "method",           "Linear fallback (ML offline)"
            );
        }
    }

    /** GET /forecast/all — forecast all products (avg weekly sales) */
    @GetMapping("/all")
    @ResponseBody
    public Map<String, Object> forecastAll(HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");

        List<Product> products = productRepo.findAll();
        List<Map<String, Object>> results = new ArrayList<>();

        for (Product p : products) {
            List<Map<String, Object>> history = buildProductHistory((long) p.getId());
            double totalOut = history.stream()
                .filter(h -> "STOCK_OUT".equals(h.get("type")))
                .mapToDouble(h -> ((Number) h.getOrDefault("quantity", 0)).doubleValue())
                .sum();
            int weeks = Math.max(history.size() / 7, 1);
            double avgWeekly = totalOut / weeks;
            results.add(Map.of("productId", p.getId(), "avg_weekly_sales", avgWeekly));
        }

        // Try to get ML forecasts for all
        try {
            String reqBody = mapper.writeValueAsString(Map.of(
                "products", products.stream().map(p -> Map.of(
                    "product_id", (long) p.getId(), "name", p.getName(),
                    "quantity", p.getQuantity()
                )).collect(Collectors.toList())
            ));
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(5)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ML_URL + "/forecast/all"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(reqBody)).build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            @SuppressWarnings("unchecked")
            Map<String, Object> mlResult = mapper.readValue(resp.body(), Map.class);
            return mlResult;
        } catch (Exception e) {
            return Map.of("results", results, "method", "Fallback (ML offline)");
        }
    }

    private List<Map<String, Object>> buildProductHistory(Long productId) {
        List<Map<String, Object>> history = new ArrayList<>();
        try {
            transactionRepo.findByProductId(productId.intValue()).forEach(t -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("type",     t.getType());
                m.put("quantity", t.getQuantity());
                m.put("date",     t.getCreatedAt() != null ? t.getCreatedAt().toString() : "");
                history.add(m);
            });
        } catch (Exception ignored) {}
        return history;
    }
}
