package com.inventorypro.ui;

import com.inventorypro.dao.ProductDAO;
import com.inventorypro.model.*;
import javafx.collections.ObservableList;
import javafx.fxml.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.io.*;
import java.net.URL;
import java.util.ResourceBundle;

public class HomeController implements Initializable, UserAware {

    @FXML private Label lblTotalProducts, lblLowStock, lblTotalValue, lblCategories, lblStatus;
    @FXML private TableView<Product> table;
    @FXML private TableColumn<Product,Integer> colId, colQty, colReorder;
    @FXML private TableColumn<Product,String>  colName, colCategory, colStatus;
    @FXML private TableColumn<Product,Double>  colPrice;
    @FXML private TextField tfSearch, tfName, tfCategory, tfQty, tfPrice, tfReorder;
    @FXML private Button btnUpdate, btnDelete;
    @FXML private BarChart<String,Number> barChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis   yAxis;

    private final ProductDAO dao = new ProductDAO();
    private User currentUser;

    @Override public void setUser(User u) {
        this.currentUser = u;
        if ("STAFF".equals(u.getRole())) {
            btnUpdate.setDisable(true);
            btnDelete.setDisable(true);
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        tfSearch.textProperty().addListener((obs, o, val) ->
            table.setItems(val.isBlank() ? dao.getAllProducts()
                                         : dao.searchProducts(val)));
        loadAll();
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorderLevel"));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow()==null || getTableRow().getItem()==null) {
                    setText(null); setStyle("");
                } else {
                    Product p = getTableRow().getItem();
                    setText(p.isLowStock() ? "⚠ Low Stock" : "✓ OK");
                    setStyle(p.isLowStock()
                        ? "-fx-text-fill:#EF4444;-fx-font-weight:bold;"
                        : "-fx-text-fill:#059669;-fx-font-weight:bold;");
                }
            }
        });
        table.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(Product p, boolean empty) {
                super.updateItem(p, empty);
                setStyle(p != null && !empty && p.isLowStock()
                    ? "-fx-background-color: #FEF2F2;" : "");
            }
        });
        table.getSelectionModel().selectedItemProperty().addListener(
            (obs, o, s) -> { if (s != null) fillForm(s); });
    }

    private void loadAll() {
        ObservableList<Product> list = dao.getAllProducts();
        table.setItems(list);
        long low   = list.stream().filter(Product::isLowStock).count();
        double val = list.stream().mapToDouble(p -> p.getPrice()*p.getQuantity()).sum();
        long cats  = list.stream().map(Product::getCategory).distinct().count();
        lblTotalProducts.setText(String.valueOf(list.size()));
        lblLowStock.setText(String.valueOf(low));
        lblTotalValue.setText(String.format("₹%.0f", val));
        lblCategories.setText(String.valueOf(cats));
        updateChart(list);
    }

    private void updateChart(ObservableList<Product> list) {
        barChart.getData().clear();
        XYChart.Series<String,Number> s1 = new XYChart.Series<>();
        XYChart.Series<String,Number> s2 = new XYChart.Series<>();
        s1.setName("Stock"); s2.setName("Reorder");
        list.forEach(p -> {
            s1.getData().add(new XYChart.Data<>(p.getName(), p.getQuantity()));
            s2.getData().add(new XYChart.Data<>(p.getName(), p.getReorderLevel()));
        });
        barChart.getData().addAll(s1, s2);
    }

    @FXML private void handleAdd() {
        if (!validate()) return;
        if (dao.addProduct(build(0))) {
            if (currentUser != null)
                dao.logAudit(currentUser.getUsername(), "ADD", "Added: "+tfName.getText());
            setStatus("✓ Product added", false); clearForm(); loadAll();
        } else setStatus("✗ Error", true);
    }

    @FXML private void handleUpdate() {
        Product sel = table.getSelectionModel().getSelectedItem();
        if (sel==null) { setStatus("Select a product", true); return; }
        if (!validate()) return;
        if (dao.updateProduct(build(sel.getId()))) {
            if (currentUser!=null)
                dao.logAudit(currentUser.getUsername(),"UPDATE","Updated: "+tfName.getText());
            setStatus("✓ Updated", false); clearForm(); loadAll();
        } else setStatus("✗ Error", true);
    }

    @FXML private void handleDelete() {
        Product sel = table.getSelectionModel().getSelectedItem();
        if (sel==null) { setStatus("Select a product", true); return; }
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete '"+sel.getName()+"'?", ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        if (a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES) {
            if (dao.deleteProduct(sel.getId())) {
                if (currentUser!=null)
                    dao.logAudit(currentUser.getUsername(),"DELETE","Deleted: "+sel.getName());
                setStatus("✓ Deleted", false); clearForm(); loadAll();
            }
        }
    }

    @FXML private void handleExportCSV() {
        try (FileWriter fw = new FileWriter("inventory_export.csv")) {
            fw.write("ID,Name,Category,Quantity,Price,Reorder Level\n");
            for (Product p : table.getItems())
                fw.write(p.getId()+","+p.getName()+","+p.getCategory()+","+
                         p.getQuantity()+","+p.getPrice()+","+p.getReorderLevel()+"\n");
            setStatus("✓ Exported to inventory_export.csv", false);
        } catch (IOException e) { setStatus("✗ Export failed", true); }
    }

    private void fillForm(Product p) {
        tfName.setText(p.getName()); tfCategory.setText(p.getCategory());
        tfQty.setText(String.valueOf(p.getQuantity()));
        tfPrice.setText(String.valueOf(p.getPrice()));
        tfReorder.setText(String.valueOf(p.getReorderLevel()));
    }
    private void clearForm() {
        tfName.clear(); tfCategory.clear(); tfQty.clear();
        tfPrice.clear(); tfReorder.clear();
        table.getSelectionModel().clearSelection();
    }
    private boolean validate() {
        try { Integer.parseInt(tfQty.getText()); Double.parseDouble(tfPrice.getText());
              Integer.parseInt(tfReorder.getText()); return true;
        } catch (NumberFormatException e) { setStatus("Qty/Price/Reorder must be numbers", true); return false; }
    }
    private Product build(int id) {
        return new Product(id, tfName.getText().trim(), tfCategory.getText().trim(),
            Integer.parseInt(tfQty.getText().trim()), Double.parseDouble(tfPrice.getText().trim()),
            Integer.parseInt(tfReorder.getText().trim()), 7, 0);
    }
    private void setStatus(String msg, boolean err) {
        lblStatus.setText(msg);
        lblStatus.setStyle(err ? "-fx-text-fill:#EF4444;-fx-font-size:11px;"
                               : "-fx-text-fill:#6366F1;-fx-font-size:11px;");
    }
}