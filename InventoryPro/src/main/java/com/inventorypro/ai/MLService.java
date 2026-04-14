package com.inventorypro.ai;

import org.json.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;

public class MLService {

    private static final String BASE = "http://localhost:5000";

    public static JSONObject forecast(String productName, int currentQty,
                                      double avgWeeklySales) {
        try {
            // Generate synthetic weekly sales history from avgWeeklySales
            JSONArray salesHistory = new JSONArray();
            double base = avgWeeklySales > 0 ? avgWeeklySales : 5.0;
            // Create 8 weeks of realistic sales data with slight variation
            salesHistory.put(Math.round(base * 0.85));
            salesHistory.put(Math.round(base * 1.10));
            salesHistory.put(Math.round(base * 0.95));
            salesHistory.put(Math.round(base * 1.05));
            salesHistory.put(Math.round(base * 0.90));
            salesHistory.put(Math.round(base * 1.15));
            salesHistory.put(Math.round(base * 1.00));
            salesHistory.put(Math.round(base * 1.08));

            JSONObject body = new JSONObject()
                .put("product_name", productName)
                .put("current_stock", currentQty)
                .put("sales", salesHistory);

            return post("/predict", body);
        } catch (Exception e) {
            return new JSONObject().put("error", e.getMessage());
        }
    }

    public static JSONObject detectAnomalies(int[] quantities, String productName) {
        try {
            JSONArray arr = new JSONArray();
            for (int q : quantities) arr.put(q);
            JSONObject body = new JSONObject()
                .put("product_name", productName)
                .put("quantities", arr);
            return post("/anomaly", body);
        } catch (Exception e) {
            return new JSONObject().put("error", e.getMessage());
        }
    }

    // Keep old signature for backward compatibility
    public static JSONObject detectAnomalies() {
        try {
            // Default test with suspicious quantities
            int[] testQty = {5, 8, 3, 6, 500, 4, 7, 9, 3, 450};
            return detectAnomalies(testQty, "All Products");
        } catch (Exception e) {
            return new JSONObject().put("error", e.getMessage());
        }
    }

    private static JSONObject post(String path, JSONObject body) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(BASE + path))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();
        HttpResponse<String> resp = HttpClient.newHttpClient()
            .send(req, HttpResponse.BodyHandlers.ofString());
        return new JSONObject(resp.body());
    }
}