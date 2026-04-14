package com.inventorypro;
//package com.inventorypro.inventorypro;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        URL fxmlUrl = MainApp.class.getResource("/com/inventorypro/login.fxml");

        if (fxmlUrl == null) {
            throw new RuntimeException(
                "Cannot find login.fxml! Check it exists at: " +
                "src/main/resources/com/inventorypro/login.fxml"
            );
        }

        FXMLLoader loader = new FXMLLoader(fxmlUrl);
        Scene scene = new Scene(loader.load(), 480, 560);
        stage.setTitle("InventoryPro");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
