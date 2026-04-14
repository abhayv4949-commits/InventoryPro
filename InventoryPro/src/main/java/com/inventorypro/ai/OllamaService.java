package com.inventorypro.ai;

import org.json.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;

public class OllamaService {

    private static final String URL   = "http://localhost:11434/api/generate";
    private static final String MODEL = "";

    public static String naturalLanguageToSQL(String userQuery) {
        String prompt = """
            You are an SQL expert. Convert the user's question into a SQL SELECT query.
            Database: inventory_pro
            Tables:
              products(id, name, category, quantity, price, reorder_level, lead_time_days, avg_weekly_sales)
              transactions(id, product_id, type, quantity, date, note)
              audit_logs(id, username, action, description, created_at)
            Rules:
              - Return ONLY the SQL query, no explanation, no markdown, no backticks.
              - ALWAYS use SELECT * unless the user specifically asks for certain columns.
              - Always use SELECT statements only. Never use INSERT, UPDATE, DELETE.
              - For low stock: WHERE quantity < reorder_level
              - For category filters: use WHERE category = 'X' (exact match, capitalized)
              - Default table is products unless user mentions transactions or audit log.
            Examples:
              "show all electronics" → SELECT * FROM products WHERE category = 'Electronics'
              "low stock items" → SELECT * FROM products WHERE quantity < reorder_level
              "show transactions" → SELECT * FROM transactions ORDER BY id DESC LIMIT 20
            User question: """ + userQuery;

        try {
            JSONObject body = new JSONObject()
                .put("model", MODEL)
                .put("prompt", prompt)
                .put("stream", false);

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

            HttpResponse<String> resp = HttpClient.newHttpClient()
                .send(req, HttpResponse.BodyHandlers.ofString());

            JSONObject json = new JSONObject(resp.body());
            return json.getString("response").trim();

        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }
}