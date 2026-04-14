package com.inventorypro.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventorypro.model.Product;
import com.inventorypro.repository.ProductRepository;
import com.inventorypro.repository.TransactionRepository;
import com.inventorypro.service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.*;
import java.util.*;

@Controller
@RequestMapping("/visual-audit")
public class VisualAuditController {

    private static final String VISION_BASE = "http://localhost:5001";
    private final ObjectMapper mapper = new ObjectMapper();

    @Autowired private ProductRepository     productRepo;
    @Autowired private TransactionRepository transactionRepo;
    @Autowired private ProductService        productService;

    /** Main page — embeds MJPEG stream from vision_server */
    @GetMapping
    public String page(HttpSession session, Model model) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        model.addAttribute("products",   productRepo.findAll());
        model.addAttribute("visionBase", VISION_BASE);

        boolean visionOnline = false;
        try {
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(2)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/health")).GET().build();
            HttpResponse<String> r = client.send(req, HttpResponse.BodyHandlers.ofString());
            visionOnline = r.statusCode() == 200;
        } catch (Exception ignored) {}

        model.addAttribute("visionOnline", visionOnline);
        return "visual-audit";
    }

    /** Proxies /start to vision server and also pushes current DB products */
    @PostMapping("/start")
    @ResponseBody
    public Map<String, Object> start(HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");
        try {
            HttpClient client = HttpClient.newHttpClient();

            // 1. Start camera
            HttpRequest startReq = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/start"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
            client.send(startReq, HttpResponse.BodyHandlers.ofString());

            // 2. Push current DB inventory to vision server for comparison
            pushDbProductsToVisionServer(client);

            return Map.of("status", "started", "products_synced", productRepo.count());
        } catch (Exception e) {
            return Map.of("error", e.getMessage(),
                          "hint", "Make sure vision_server.py is running on port 5001");
        }
    }

    /** Trigger a freeze-frame audit and get discrepancy report */
    @PostMapping("/audit")
    @ResponseBody
    public Map<String, Object> audit(HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/audit"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build();
            HttpResponse<String> r = client.send(req, HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> result = mapper.readValue(r.body(), Map.class);

            String username = (String) session.getAttribute("username");
            int issues = ((Number) result.getOrDefault("total_issues", 0)).intValue();
            productService.logAudit(username, "VISUAL_AUDIT",
                "Visual audit: " + result.getOrDefault("total_detected", 0) +
                " items detected, " + issues + " discrepancies — " + result.getOrDefault("status", ""));

            return result;
        } catch (Exception e) {
            return Map.of("error", e.getMessage(),
                          "hint", "Make sure camera is started first");
        }
    }

    /** Proxy live counts (called by JSP page via AJAX every 300ms) */
    @GetMapping("/counts")
    @ResponseBody
    public Map<String, Object> counts() {
        try {
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(1)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/counts")).GET().build();
            HttpResponse<String> r = client.send(req, HttpResponse.BodyHandlers.ofString());
            @SuppressWarnings("unchecked")
            Map<String, Object> result = mapper.readValue(r.body(), Map.class);
            return result;
        } catch (Exception e) {
            return Map.of("error", "vision server offline", "running", false);
        }
    }

    /** Stop the camera */
    @PostMapping("/stop")
    @ResponseBody
    public Map<String, Object> stop() {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/stop"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
            client.send(req, HttpResponse.BodyHandlers.ofString());
            return Map.of("status", "stopped");
        } catch (Exception e) {
            return Map.of("error", e.getMessage());
        }
    }

    /** Update confidence threshold */
    @PostMapping("/conf")
    @ResponseBody
    public Map<String, Object> conf(@RequestBody Map<String, Object> body) {
        try {
            HttpClient client = HttpClient.newHttpClient();
            String reqBody = mapper.writeValueAsString(body);
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/conf"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(reqBody)).build();
            client.send(req, HttpResponse.BodyHandlers.ofString());
            return Map.of("ok", true);
        } catch (Exception e) {
            return Map.of("error", e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Scheduled Inventory Sync — polls vision_server every 3 seconds
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Every 3 seconds, polls /inventory_changes from vision_server.
     * For each change detected:
     *   - Records a Transaction (IN or OUT) in the DB
     *   - Updates the Product quantity in the DB
     *   - Logs to AuditLog
     */
    @Scheduled(fixedDelay = 3000)
    public void pollInventoryChanges() {
        try {
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(1)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(VISION_BASE + "/inventory_changes")).GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> body = mapper.readValue(resp.body(), Map.class);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> changes =
                (List<Map<String, Object>>) body.getOrDefault("changes", List.of());

            for (Map<String, Object> change : changes) {
                String productName = (String) change.get("product");
                int    delta       = ((Number) change.get("delta")).intValue();
                String type        = (String) change.get("type"); // "IN" or "OUT"
                int    absQty      = Math.abs(delta);

                // Find product in DB by name (case-insensitive)
                List<Product> matches = productRepo
                    .findByNameContainingIgnoreCaseOrCategoryContainingIgnoreCase(
                        productName, "");

                Product product = matches.stream()
                    .filter(p -> p.getName().equalsIgnoreCase(productName))
                    .findFirst()
                    .orElse(null);

                if (product == null) {
                    System.out.println("[VisualAudit] Product not found in DB: " + productName);
                    continue;
                }

                // Update product quantity
                int newQty = product.getQuantity() + (type.equals("IN") ? absQty : -absQty);
                newQty = Math.max(0, newQty); // never go below 0
                product.setQuantity(newQty);
                productRepo.save(product);

                // Record transaction
                productService.addTransaction(
                    product.getId(),
                    type.equals("IN") ? "IN" : "OUT",
                    absQty,
                    "visual-audit",
                    "Auto-detected by camera (visual audit)"
                );

                // Audit log
                productService.logAudit(
                    "visual-audit",
                    "VISUAL_" + type,
                    "Camera detected " + type + " " + absQty + "x " + productName +
                    " → new qty: " + newQty
                );

                System.out.println("[VisualAudit] Updated " + productName +
                    " qty " + (type.equals("IN") ? "+" : "-") + absQty +
                    " → " + newQty);
            }

            // After processing changes, re-sync updated DB back to vision server
            if (!changes.isEmpty()) {
                pushDbProductsToVisionServer(client);
            }

        } catch (Exception ignored) {
            // Vision server offline — silently skip
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helper
    // ─────────────────────────────────────────────────────────────────────────

    private void pushDbProductsToVisionServer(HttpClient client) throws Exception {
        List<Product> products = productRepo.findAll();
        List<Map<String, Object>> dbList = new ArrayList<>();
        for (Product p : products) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name",     p.getName());
            m.put("quantity", p.getQuantity());
            m.put("category", p.getCategory());
            dbList.add(m);
        }
        String body = mapper.writeValueAsString(Map.of("products", dbList));
        HttpRequest dbReq = HttpRequest.newBuilder()
            .uri(URI.create(VISION_BASE + "/db_products"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        client.send(dbReq, HttpResponse.BodyHandlers.ofString());
    }
}