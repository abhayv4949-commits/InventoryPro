package com.inventorypro.ui;

import com.inventorypro.dao.*;
import com.inventorypro.model.*;
import javafx.collections.ObservableList;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.net.URL;
import java.util.ResourceBundle;

public class TransactionController implements Initializable, UserAware {

    @FXML private TableView<Transaction> table;
    @FXML private TableColumn<Transaction,Integer> colId, colQty;
    @FXML private TableColumn<Transaction,String>  colProduct, colType, colDate, colNote;
    @FXML private ComboBox<String> cbProduct, cbType;
    @FXML private TextField tfQty, tfNote;
    @FXML private Label lblStatus, lblTotal;

    private final TransactionDAO txDAO  = new TransactionDAO();
    private final ProductDAO     prodDAO= new ProductDAO();
    private User currentUser;

    @Override public void setUser(User u) { this.currentUser = u; }

    @Override public void initialize(URL url, ResourceBundle rb) {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colNote.setCellValueFactory(new PropertyValueFactory<>("note"));

        // Color IN = green, OUT = red
        colType.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item==null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle("IN".equals(item)
                    ? "-fx-text-fill:#059669;-fx-font-weight:bold;"
                    : "-fx-text-fill:#EF4444;-fx-font-weight:bold;");
            }
        });

        cbType.getItems().addAll("IN", "OUT", "ADJUSTMENT");
        cbType.getSelectionModel().selectFirst();

        prodDAO.getAllProducts().forEach(p -> cbProduct.getItems().add(p.getName()));
        if (!cbProduct.getItems().isEmpty()) cbProduct.getSelectionModel().selectFirst();

        loadAll();
    }

    private void loadAll() {
        ObservableList<Transaction> list = txDAO.getAll();
        table.setItems(list);
        lblTotal.setText("Total: " + list.size() + " transactions");
    }

    @FXML private void handleAdd() {
        if (cbProduct.getValue()==null || tfQty.getText().isBlank()) {
            lblStatus.setText("Select product and enter quantity."); return;
        }
        try {
            int productId = prodDAO.getAllProducts().stream()
                .filter(p -> p.getName().equals(cbProduct.getValue()))
                .mapToInt(Product::getId).findFirst().orElse(-1);
            if (productId == -1) { lblStatus.setText("Product not found."); return; }

            txDAO.add(productId, cbType.getValue(),
                      Integer.parseInt(tfQty.getText().trim()),
                      tfNote.getText().trim());

            if (currentUser != null)
                prodDAO.logAudit(currentUser.getUsername(), "TRANSACTION",
                    cbType.getValue() + " " + tfQty.getText() +
                    " units of " + cbProduct.getValue());

            lblStatus.setText("✓ Transaction recorded");
            tfQty.clear(); tfNote.clear(); loadAll();

        } catch (NumberFormatException e) {
            lblStatus.setText("Quantity must be a number.");
        }
    }
}