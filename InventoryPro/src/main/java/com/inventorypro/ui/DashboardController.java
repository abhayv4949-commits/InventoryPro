package com.inventorypro.ui;

import com.inventorypro.model.User;
import javafx.application.Platform;
import javafx.fxml.*;
import javafx.scene.layout.*;
import javafx.scene.control.Button;
import java.net.URL;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    @FXML private StackPane contentPane;
    @FXML private javafx.scene.control.Label lblUsername, lblRole;

    @FXML private Button btnDashboard;
    @FXML private Button btnProducts;
    @FXML private Button btnTransactions;
    @FXML private Button btnAuditLog;
    @FXML private Button btnNLP;
    @FXML private Button btnForecast;
    @FXML private Button btnAnomaly;
    @FXML private Button btnCSV;

    private static final String STYLE_ACTIVE =
        "-fx-background-color:#EEF2FF;-fx-text-fill:#6366F1;-fx-font-size:13px;" +
        "-fx-font-weight:bold;-fx-padding:10 16;-fx-background-radius:8;-fx-cursor:hand;";

    private static final String STYLE_INACTIVE =
        "-fx-background-color:transparent;-fx-text-fill:#475569;-fx-font-size:13px;" +
        "-fx-padding:10 16;-fx-background-radius:8;-fx-cursor:hand;";

    private User currentUser;
    private Button activeNavButton;

    @Override
    public void initialize(URL url, ResourceBundle rb) {}

    public void initUser(User user) {
        this.currentUser = user;
        lblUsername.setText(user.getUsername());
        lblRole.setText(user.getRole());
        loadPage("home.fxml");
        Platform.runLater(() -> setActiveNav(btnDashboard));
    }

    private void loadPage(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/inventorypro/" + fxml));
            javafx.scene.Node loaded = loader.load();
            contentPane.getChildren().setAll(loaded);
            Object ctrl = loader.getController();
            if (ctrl instanceof UserAware) ((UserAware) ctrl).setUser(currentUser);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setActiveNav(Button btn) {
        if (btn == null) return;
        if (activeNavButton != null)
            activeNavButton.setStyle(STYLE_INACTIVE);
        activeNavButton = btn;
        activeNavButton.setStyle(STYLE_ACTIVE);
    }

    @FXML private void showDashboard()    { setActiveNav(btnDashboard);    loadPage("home.fxml"); }
    @FXML private void showProducts()     { setActiveNav(btnProducts);     loadPage("home.fxml"); }
    @FXML private void showTransactions() { setActiveNav(btnTransactions); loadPage("transactions.fxml"); }
    @FXML private void showAuditLog()     { setActiveNav(btnAuditLog);     loadPage("auditlog.fxml"); }
    @FXML private void showNLP()          { setActiveNav(btnNLP);          loadPage("nlp.fxml"); }
    @FXML private void showForecast()     { setActiveNav(btnForecast);     loadPage("forecast.fxml"); }
    @FXML private void showAnomaly()      { setActiveNav(btnAnomaly);      loadPage("anomaly.fxml"); }
    @FXML private void showCSV()          { setActiveNav(btnCSV);          loadPage("csvimport.fxml"); }

    @FXML private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/inventorypro/login.fxml"));
            javafx.stage.Stage stage = (javafx.stage.Stage)
                contentPane.getScene().getWindow();
            stage.setScene(new javafx.scene.Scene(loader.load(), 480, 560));
            stage.setTitle("InventoryPro");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}