package com.inventorypro.ui;

import com.inventorypro.dao.AuditLogDAO;
import com.inventorypro.model.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.net.URL;
import java.util.ResourceBundle;

public class AuditLogController implements Initializable, UserAware {

    @FXML private TableView<AuditLogEntry> table;
    @FXML private TableColumn<AuditLogEntry,Integer> colId;
    @FXML private TableColumn<AuditLogEntry,String>  colUser, colAction,
                                                      colDesc, colTime;
    @FXML private TextField tfSearch;
    @FXML private Label lblTotal;

    private final AuditLogDAO dao = new AuditLogDAO();

    @Override public void setUser(User u) {}

    @Override public void initialize(URL url, ResourceBundle rb) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        colAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        colTime.setCellValueFactory(new PropertyValueFactory<>("timestamp"));

        colAction.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item==null) { setText(null); setStyle(""); return; }
                setText(item);
                String color = item.startsWith("DELETE") ? "#EF4444"
                             : item.startsWith("ADD")    ? "#059669"
                             : "#6366F1";
                setStyle("-fx-text-fill:"+color+";-fx-font-weight:bold;");
            }
        });

        var list = dao.getAll();
        table.setItems(list);
        lblTotal.setText(list.size() + " audit entries");

        tfSearch.textProperty().addListener((obs, o, val) -> {
            if (val.isBlank()) { table.setItems(dao.getAll()); return; }
            table.setItems(dao.getAll().filtered(e ->
                e.getUsername().contains(val) ||
                e.getAction().contains(val) ||
                e.getDescription().contains(val)));
        });
    }
}