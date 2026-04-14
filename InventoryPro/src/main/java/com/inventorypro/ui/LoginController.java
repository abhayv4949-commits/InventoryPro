package com.inventorypro.ui;

import com.inventorypro.dao.UserDAO;
import com.inventorypro.model.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField     tfUsername;
    @FXML private PasswordField tfPassword;
    @FXML private Label         lblError;
    @FXML private Button        btnLogin;

    private final UserDAO userDAO = new UserDAO();

    @FXML
    private void handleLogin() {
        String username = tfUsername.getText().trim();
        String password = tfPassword.getText().trim();

        if (username.isBlank() || password.isBlank()) {
            lblError.setText("Please enter username and password.");
            return;
        }

        User user = userDAO.login(username, password);
        if (user != null) {
            try {
                FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/inventorypro/dashboard.fxml"));
                Stage stage = (Stage) btnLogin.getScene().getWindow();
                stage.setScene(new Scene(loader.load(), 1200, 720));
                stage.setTitle("InventoryPro — " + user.getUsername());
                stage.setResizable(true);
                DashboardController ctrl = loader.getController();
                ctrl.initUser(user);
            } catch (Exception e) { e.printStackTrace(); }
        } else {
            lblError.setText("Invalid username or password!");
            lblError.setStyle("-fx-text-fill: red;");
        }
    }
}