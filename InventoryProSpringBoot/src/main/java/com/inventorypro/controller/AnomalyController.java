package com.inventorypro.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventorypro.model.Transaction;
import com.inventorypro.repository.ProductRepository;
import com.inventorypro.repository.TransactionRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/anomaly")
public class AnomalyController {

    private static final String ML_URL = "http://localhost:5000";

    @Autowired private TransactionRepository transactionRepo;
    @Autowired private ProductRepository     productRepo;
    @Autowired private ObjectMapper mapper;

    @GetMapping
    public String page(HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        return "anomaly";
    }

    /** GET /anomaly/transactions — load all transactions as JSON */
    @GetMapping("/transactions")
    @ResponseBody
    public Map<String, Object> getTransactions(HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");
        List<Map<String, Object>> txns = buildTransactionList();
        return Map.of("transactions", txns);
    }

    /** POST /anomaly/detect — run Isolation Forest; fallback to rule-based */
    @PostMapping("/detect")
    @ResponseBody
    public Map<String, Object> detect(HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");

        List<Map<String, Object>> txns = buildTransactionList();

        // ── Try Flask ML service ──────────────────────────────────────────
        try {
            String requestBody = mapper.writeValueAsString(Map.of("transactions", txns));
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(3)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ML_URL + "/anomaly/detect"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody)).build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> mlResult = mapper.readValue(resp.body(), Map.class);
            mlResult.put("transactions", txns);
            mlResult.put("method", "Isolation Forest (ML)");
            return mlResult;
        } catch (Exception e) {
            // ── Rule-based fallback: flag qty > 100 ──────────────────────
            List<Map<String, Object>> anomalies = txns.stream()
                .filter(t -> ((Number) t.getOrDefault("quantity", 0)).intValue() > 100)
                .collect(Collectors.toList());

            return Map.of(
                "transactions", txns,
                "anomalies",    anomalies,
                "method",       "Rule-based fallback (qty > 100)",
                "ml_offline",   true
            );}}
    private List<Map<String, Object>> buildTransactionList() {
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<Transaction> txns = transactionRepo.findAllByOrderByIdDesc();
            for (Transaction t : txns) {
                String productName = productRepo.findById(t.getProductId())
                    .map(p -> p.getName())
                    .orElse("Product #" + t.getProductId());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id",          t.getId());
                m.put("product",     productName);
                m.put("productName", productName);
                m.put("type",        t.getType());
                m.put("quantity",    t.getQuantity());
                m.put("date",        t.getCreatedAt() != null ? t.getCreatedAt().toString() : "");
                m.put("note",        t.getNote() != null ? t.getNote() : "");
                result.add(m);
            }
        } catch (Exception e) {
            // Return empty list if repo call fails
        }
        return result;
    }
}
