package com.inventorypro.ui;

import com.inventorypro.ai.MLService;
import com.inventorypro.dao.TransactionDAO;
import com.inventorypro.model.*;
import javafx.application.Platform;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import org.json.*;
import java.net.URL;
import java.util.ResourceBundle;

public class AnomalyController implements Initializable, UserAware {

    @FXML private TableView<Transaction> tblTransactions;
    @FXML private TableColumn<Transaction,Integer> colId, colQty;
    @FXML private TableColumn<Transaction,String>  colProduct, colType, colDate, colNote;
    @FXML private Label lblStatus, lblAnomalyCount;
    @FXML private TextArea taResults;

    private final TransactionDAO dao = new TransactionDAO();

    @Override public void setUser(User u) {}

    @Override public void initialize(URL url, ResourceBundle rb) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colNote.setCellValueFactory(new PropertyValueFactory<>("note"));

        tblTransactions.setRowFactory(tv -> new TableRow<Transaction>() {
            @Override protected void updateItem(Transaction t, boolean empty) {
                super.updateItem(t, empty);
                setStyle(t != null && !empty && t.getQuantity() > 100
                    ? "-fx-background-color: #FEF2F2;" : "");
            }
        });

        tblTransactions.setItems(dao.getAll());
        lblStatus.setText("Showing all transactions. Click 'Detect Anomalies' to run AI scan.");
    }

    @FXML private void handleDetect() {
        lblStatus.setText("🤖 Running Isolation Forest anomaly detection...");
        taResults.clear();

        new Thread(() -> {
            JSONObject result = MLService.detectAnomalies();
            Platform.runLater(() -> {
                if (result.has("error")) {
                    lblStatus.setText("✗ ML service offline — running rule-based detection.");
                    runRuleBasedDetection();
                } else {
                    JSONArray anomalies = result.optJSONArray("anomalies");
                    if (anomalies != null && anomalies.length() > 0) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("🚨 Anomalies detected by Isolation Forest:\n\n");
                        for (int i = 0; i < anomalies.length(); i++) {
                            JSONObject a = anomalies.getJSONObject(i);
                            sb.append("• ").append(a.optString("product"))
                              .append(" | Qty: ").append(a.optInt("quantity"))
                              .append(" | Score: ").append(
                                  String.format("%.3f", a.optDouble("score")))
                              .append("\n");
                        }
                        taResults.setText(sb.toString());
                        lblAnomalyCount.setText(String.valueOf(anomalies.length()));
                        lblStatus.setText("✓ " + anomalies.length() + " anomalies detected");
                    } else {
                        taResults.setText("✓ No anomalies detected. All transactions normal.");
                        lblAnomalyCount.setText("0");
                        lblStatus.setText("✓ Analysis complete — no anomalies");
                    }
                }
            });
        }).start();
    }

    private void runRuleBasedDetection() {
        var transactions = dao.getAll();
        StringBuilder sb = new StringBuilder("📊 Rule-Based Anomaly Detection:\n\n");
        int count = 0;
        for (Transaction t : transactions) {
            if (t.getQuantity() > 100) {
                sb.append("🚨 SUSPICIOUS: ").append(t.getProductName())
                  .append(" — ").append(t.getType()).append(" of ")
                  .append(t.getQuantity()).append(" units on ").append(t.getDate()).append("\n");
                count++;
            }
        }
        if (count == 0) sb.append("✓ No suspicious transactions found.");
        final int c = count;
        final String s = sb.toString();
        Platform.runLater(() -> {
            taResults.setText(s);
            lblAnomalyCount.setText(String.valueOf(c));
            lblStatus.setText("✓ Rule-based detection complete — " + c + " flagged");
        });
    }
}