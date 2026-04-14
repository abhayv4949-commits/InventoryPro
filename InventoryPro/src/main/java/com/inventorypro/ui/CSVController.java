package com.inventorypro.ui;

import com.inventorypro.dao.ProductDAO;
import com.inventorypro.model.*;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.apache.commons.csv.*;
import java.io.*;
import java.net.URL;
import java.util.ResourceBundle;

public class CSVController implements Initializable, UserAware {

    @FXML private TableView<Product> table;
    @FXML private TableColumn<Product,Integer> colQty, colReorder;
    @FXML private TableColumn<Product,String>  colName, colCategory;
    @FXML private TableColumn<Product,Double>  colPrice;
    @FXML private Label lblStatus, lblCount;
    @FXML private Button btnImport;

    private final ProductDAO dao = new ProductDAO();
    private User currentUser;
    private ObservableList<Product> previewList = FXCollections.observableArrayList();

    @Override public void setUser(User u) { this.currentUser = u; }

    @Override public void initialize(URL url, ResourceBundle rb) {
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
        table.setItems(previewList);
    }

    @FXML private void handleChooseFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select CSV File");
        fc.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fc.showOpenDialog(null);
        if (file == null) return;

        previewList.clear();
        int loaded = 0, errors = 0;

        try (Reader reader = new FileReader(file);
             CSVParser parser = CSVFormat.DEFAULT
                 .withFirstRecordAsHeader()
                 .withIgnoreHeaderCase()
                 .withTrim()
                 .parse(reader)) {

            for (CSVRecord rec : parser) {
                try {
                    Product p = new Product(0,
                        rec.get("name"),
                        rec.isMapped("category") ? rec.get("category") : "General",
                        Integer.parseInt(rec.get("quantity")),
                        rec.isMapped("price") ? Double.parseDouble(rec.get("price")) : 0,
                        rec.isMapped("reorder_level") ?
                            Integer.parseInt(rec.get("reorder_level")) : 10,
                        7, 0);
                    previewList.add(p);
                    loaded++;
                } catch (Exception e) { errors++; }
            }
            lblStatus.setText("✓ Preview: " + loaded + " products loaded" +
                (errors>0 ? " (" + errors + " rows skipped)" : ""));
            lblCount.setText(String.valueOf(loaded));
            btnImport.setDisable(false);

        } catch (IOException e) {
            lblStatus.setText("✗ Error reading file: " + e.getMessage());
        }
    }

    @FXML private void handleImport() {
        int success = 0;
        for (Product p : previewList) {
            if (dao.addProduct(p)) success++;
        }
        if (currentUser != null)
            dao.logAudit(currentUser.getUsername(), "CSV_IMPORT",
                "Imported " + success + " products from CSV");
        lblStatus.setText("✓ " + success + " products imported to database!");
        previewList.clear();
        btnImport.setDisable(true);
    }
}