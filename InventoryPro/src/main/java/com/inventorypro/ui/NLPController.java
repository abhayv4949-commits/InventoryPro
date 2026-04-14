package com.inventorypro.ui;

import com.inventorypro.DBConnection;
import com.inventorypro.ai.OllamaService;
import com.inventorypro.dao.ProductDAO;
import com.inventorypro.model.User;
import javafx.application.Platform;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import java.net.URL;
import java.sql.*;
import java.util.*;

public class NLPController implements Initializable, UserAware {

    @FXML private TextField    tfQuery;
    @FXML private Label        lblStatus;
    @FXML private TextArea     taSQL;
    @FXML private TableView<ObservableList<String>> tblResults;
    @FXML private ListView<String> listHistory;

    private final List<String> history = new ArrayList<>();
    private final ProductDAO   dao     = new ProductDAO();

    @Override public void setUser(User u) {}
    @Override public void initialize(URL url, ResourceBundle rb) {
        // Suggestions
        listHistory.setOnMouseClicked(e -> {
            if (listHistory.getSelectionModel().getSelectedItem() != null)
                tfQuery.setText(listHistory.getSelectionModel().getSelectedItem());
        });
        listHistory.setItems(FXCollections.observableArrayList(
            "Show all low stock products",
            "Show all electronics products",
            "Products with price greater than 1000",
            "Show last 10 transactions",
            "Count products by category"
        ));
    }

    @FXML private void handleQuery() {
        String q = tfQuery.getText().trim();
        if (q.isBlank()) return;
        lblStatus.setText("🤖 Asking Ollama...");
        taSQL.clear(); tblResults.getColumns().clear(); tblResults.getItems().clear();

        new Thread(() -> {
            String sql = OllamaService.naturalLanguageToSQL(q);
            Platform.runLater(() -> {
                taSQL.setText(sql);
                if (sql.startsWith("ERROR")) {
                    lblStatus.setText("✗ Ollama error — is it running? (ollama serve)");
                } else {
                    executeSQL(sql);
                    history.add(0, q);
                    if (history.size() > 10) history.remove(history.size()-1);
                    listHistory.setItems(FXCollections.observableArrayList(history));
                }
            });
        }).start();
    }

    @SuppressWarnings("unchecked")
    private void executeSQL(String sql) {
        tblResults.getColumns().clear();
        tblResults.getItems().clear();
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();

            for (int i = 1; i <= cols; i++) {
                final int col = i - 1;
                TableColumn<ObservableList<String>, String> tc =
                    new TableColumn<>(meta.getColumnName(i));
                tc.setCellValueFactory(data ->
                    new javafx.beans.property.SimpleStringProperty(
                        data.getValue().get(col)));
                tc.setPrefWidth(120);
                tblResults.getColumns().add(tc);
            }

            int rowCount = 0;
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= cols; i++) row.add(rs.getString(i));
                tblResults.getItems().add(row);
                rowCount++;
            }
            lblStatus.setText("✓ " + rowCount + " rows returned");

        } catch (Exception e) {
            lblStatus.setText("✗ SQL Error: " + e.getMessage());
        }
    }
}