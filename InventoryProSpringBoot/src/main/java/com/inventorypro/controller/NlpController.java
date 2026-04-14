package com.inventorypro.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventorypro.repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.net.http.*;
import java.util.*;
@Controller
@RequestMapping("/nlp")
public class NlpController {
    private static final String OLLAMA_URL = "http://localhost:11434";
    private static final String MODEL      = "llama3.2";
    @Autowired private JdbcTemplate    jdbc;
    @Autowired private ObjectMapper    mapper;
    @Autowired private ProductRepository productRepo;
    /** NLP query page */
    @GetMapping
    public String page(HttpSession session) {
        if (session.getAttribute("username") == null) return "redirect:/login";
        return "nlp";
    }
    /** POST /nlp/query  — translates natural language → SQL → executes → returns JSON */
    @PostMapping("/query")
    @ResponseBody
    public Map<String, Object> query(@RequestBody Map<String, String> body,
                                     HttpSession session) {
        if (session.getAttribute("username") == null)
            return Map.of("error", "not authenticated");
        String question = body.getOrDefault("question", "").trim();
        if (question.isEmpty()) return Map.of("error", "Empty question");
        // ── 1. Build schema context ──────────────────────────────────────────
        String schema = """
            MySQL database schema:
            products(id INT, name VARCHAR, category VARCHAR, quantity INT, price DOUBLE, reorder_level INT)
            transactions(id INT, product_id INT, type VARCHAR, quantity INT, performed_by VARCHAR, note VARCHAR, created_at DATETIME)
            audit_logs(id INT, username VARCHAR, action VARCHAR, description TEXT, timestamp DATETIME)
            users(id INT, username VARCHAR, role VARCHAR)
            
            Rules:
            - Only generate SELECT queries, never INSERT/UPDATE/DELETE/DROP
            - Use table aliases for clarity
            - Return ONLY the SQL query, no explanation, no backticks, no markdown
            """;

        String prompt = schema + "\nQuestion: " + question + "\nSQL:";

        // ── 2. Call Ollama ──────────────────────────────────────────────────
        String sql = null;
        try {
            String ollamaBody = mapper.writeValueAsString(Map.of(
                "model",  MODEL,
                "prompt", prompt,
                "stream", false
            ));
            HttpClient client = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10)).build();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL + "/api/generate"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(ollamaBody)).build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> ollamaResp = mapper.readValue(resp.body(), Map.class);
            sql = ((String) ollamaResp.getOrDefault("response", "")).trim();

            // Clean up any markdown wrapping
            sql = sql.replaceAll("(?i)```sql", "").replaceAll("```", "").trim();
            if (sql.toLowerCase().startsWith("sql")) sql = sql.substring(3).trim();

        } catch (Exception e) {
            return Map.of("error", "Ollama not available. Start Ollama with: ollama serve",
                          "sql", "");
        }

        // ── 3. Safety check: only allow SELECT ──────────────────────────────
        if (!sql.trim().toLowerCase().startsWith("select")) {
            return Map.of("error", "Only SELECT queries are allowed for safety.",
                          "sql", sql);
        }

        // ── 4. Execute SQL ───────────────────────────────────────────────────
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(sql);
            List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.get(0).keySet());
            return Map.of("sql", sql, "columns", columns, "rows", rows);
        } catch (Exception e) {
            return Map.of("error", "SQL execution error: " + e.getMessage(), "sql", sql);
        }
    }
}
