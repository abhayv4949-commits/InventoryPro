package com.inventorypro.dao;

import com.inventorypro.DBConnection;
import com.inventorypro.model.Product;
import javafx.collections.*;
import java.sql.*;

public class ProductDAO {

    public ObservableList<Product> getAllProducts() {
        ObservableList<Product> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM products ORDER BY id";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public ObservableList<Product> searchProducts(String keyword) {
        ObservableList<Product> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM products WHERE name LIKE ? OR category LIKE ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public boolean addProduct(Product p) {
        String sql = "INSERT INTO products(name,category,quantity,price," +
                     "reorder_level,lead_time_days,avg_weekly_sales) VALUES(?,?,?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setInt   (3, p.getQuantity());
            ps.setDouble(4, p.getPrice());
            ps.setInt   (5, p.getReorderLevel());
            ps.setInt   (6, p.getLeadTimeDays());
            ps.setDouble(7, p.getAvgWeeklySales());
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public boolean updateProduct(Product p) {
        String sql = "UPDATE products SET name=?,category=?,quantity=?," +
                     "price=?,reorder_level=?,lead_time_days=?,avg_weekly_sales=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setInt   (3, p.getQuantity());
            ps.setDouble(4, p.getPrice());
            ps.setInt   (5, p.getReorderLevel());
            ps.setInt   (6, p.getLeadTimeDays());
            ps.setDouble(7, p.getAvgWeeklySales());
            ps.setInt   (8, p.getId());
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public boolean deleteProduct(int id) {
        String sql = "DELETE FROM products WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }

    public void logAudit(String username, String action, String description) {
        String sql = "INSERT INTO audit_logs(username,action,description) VALUES(?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, action);
            ps.setString(3, description);
            ps.executeUpdate();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("id"),
            rs.getString("name"),
            rs.getString("category"),
            rs.getInt("quantity"),
            rs.getDouble("price"),
            rs.getInt("reorder_level"),
            rs.getInt("lead_time_days"),
            rs.getDouble("avg_weekly_sales")
        );
    }
}