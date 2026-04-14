package com.inventorypro.ui;

import com.inventorypro.ai.MLService;
import com.inventorypro.dao.ProductDAO;
import com.inventorypro.model.*;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import org.json.JSONObject;
import java.net.URL;
import java.util.ResourceBundle;
import org.json.JSONArray;

public class ForecastController implements Initializable, UserAware {

    @FXML private ComboBox<String> cbProduct;
    @FXML private Label lblForecast, lblDaysLeft, lblStatus;
    @FXML private TextArea lblRecommendation;
    @FXML private TableView<Product> tblProducts;
    @FXML private TableColumn<Product,String>  colName, colCategory;
    @FXML private TableColumn<Product,Integer> colQty, colReorder;
    @FXML private TableColumn<Product,Double>  colWeeklySales, colPrice;

    private final ProductDAO dao = new ProductDAO();
    private ObservableList<Product> products;

    @Override public void setUser(User u) {}

    @Override public void initialize(URL url, ResourceBundle rb) {
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
        colWeeklySales.setCellValueFactory(new PropertyValueFactory<>("avgWeeklySales"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));

        products = dao.getAllProducts();
        tblProducts.setItems(products);

        products.forEach(p -> cbProduct.getItems().add(p.getName()));
        if (!cbProduct.getItems().isEmpty()) cbProduct.getSelectionModel().selectFirst();
    }

    @FXML private void handleForecast() {
        String name = cbProduct.getSelectionModel().getSelectedItem();
        if (name == null) return;

        Product p = products.stream().filter(x -> x.getName().equals(name))
                            .findFirst().orElse(null);
        if (p == null) return;

        lblStatus.setText("📡 Calling ML service...");

        new Thread(() -> {
            JSONObject result = MLService.forecast(p.getName(),
                p.getQuantity(), p.getAvgWeeklySales());
            Platform.runLater(() -> {
                if (result.has("error")) {
                    lblStatus.setText("✗ ML service offline. Start Python first.");
                    lblForecast.setText("N/A");
                } else {
                    // Python returns forecast array - get next 4 weeks total
                    double forecast = 0;
                    if (result.has("forecast")) {
                        JSONArray arr = result.optJSONArray("forecast");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++)
                                forecast += arr.optDouble(i, 0);
                        }
                    } else {
                        forecast = result.optDouble("forecast_7_days",
                                   result.optDouble("predicted_demand", 0));
                    }

                    double daysLeft = p.getAvgWeeklySales() > 0
                        ? (p.getQuantity() / p.getAvgWeeklySales()) * 7 : 999;

                    lblForecast.setText(String.format("%.0f units", forecast));
                    lblDaysLeft.setText(String.format("%.0f days", daysLeft));
                    lblStatus.setText("✓ Prophet+XGBoost forecast complete");

                    String rec;
                    if (daysLeft < 7)
                        rec = "🚨 URGENT: Reorder " + p.getName() + " immediately!\n" +
                              "Estimated demand next 4 weeks: " + String.format("%.0f", forecast) + " units\n" +
                              "Days of stock left: " + String.format("%.0f", daysLeft);
                    else if (daysLeft < 14)
                        rec = "⚠ Order " + p.getName() + " within the week.\n" +
                              "Estimated demand next 4 weeks: " + String.format("%.0f", forecast) + " units\n" +
                              "Days of stock left: " + String.format("%.0f", daysLeft);
                    else
                        rec = "✓ " + p.getName() + " stock looks healthy.\n" +
                              "Estimated demand next 4 weeks: " + String.format("%.0f", forecast) + " units\n" +
                              "Days of stock left: " + String.format("%.0f", daysLeft);

                    lblRecommendation.setText(rec);
                }
            });
        }).start();
    }

    @FXML private void handleForecastAll() {
        lblStatus.setText("📡 Running forecasts for all products...");
        new Thread(() -> {
            StringBuilder sb = new StringBuilder();
            for (Product p : products) {
                if (p.getAvgWeeklySales() > 0) {
                    double daysLeft = (p.getQuantity() / p.getAvgWeeklySales()) * 7;
                    if (daysLeft < 14)
                        sb.append("⚠ ").append(p.getName())
                          .append(": ~").append(String.format("%.0f", daysLeft))
                          .append(" days left\n");
                }
            }
            String msg = sb.length() > 0 ? sb.toString() : "✓ All products have healthy stock";
            Platform.runLater(() -> {
                lblRecommendation.setText(msg);
                lblStatus.setText("✓ Batch forecast done");
            });
        }).start();
    }
}