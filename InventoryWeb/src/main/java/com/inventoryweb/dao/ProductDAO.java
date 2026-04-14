package com.inventoryweb.dao;

import com.inventoryweb.model.Product;
import java.sql.*;
import java.util.*;

public class ProductDAO {

    private static final String URL  = "jdbc:mysql://localhost:3306/inventory_pro";
    private static final String USER = "root";
    private static final String PASS = "abhayv1403";  // ← your MySQL password

    private Connection getConn() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    // LOGIN
    public boolean validateUser(String username, String password) {
        String sql = "SELECT * FROM users WHERE username=? AND password=?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username); ps.setString(2, password);
            return ps.executeQuery().next();
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public String getUserRole(String username) {
        String sql = "SELECT role FROM users WHERE username=?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("role");
        } catch (SQLException e) { e.printStackTrace(); }
        return "STAFF";
    }

    // READ ALL
    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products ORDER BY id";
        try (Connection c = getConn();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // SEARCH
    public List<Product> searchProducts(String keyword) {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE name LIKE ? OR category LIKE ?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // GET BY ID
    public Product getById(int id) {
        String sql = "SELECT * FROM products WHERE id=?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // INSERT
    public boolean addProduct(Product p) {
        String sql = "INSERT INTO products(name,category,quantity,price,reorder_level) VALUES(?,?,?,?,?)";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName()); ps.setString(2, p.getCategory());
            ps.setInt(3, p.getQuantity()); ps.setDouble(4, p.getPrice());
            ps.setInt(5, p.getReorderLevel());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // UPDATE
    public boolean updateProduct(Product p) {
        String sql = "UPDATE products SET name=?,category=?,quantity=?,price=?,reorder_level=? WHERE id=?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.getName()); ps.setString(2, p.getCategory());
            ps.setInt(3, p.getQuantity()); ps.setDouble(4, p.getPrice());
            ps.setInt(5, p.getReorderLevel()); ps.setInt(6, p.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // DELETE
    public boolean deleteProduct(int id) {
        String sql = "DELETE FROM products WHERE id=?";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // ADD TRANSACTION
    public boolean addTransaction(int productId, String type, int qty,
                                  String performedBy, String note) {
        String sql = "INSERT INTO transactions(product_id,type,quantity,performed_by,note) VALUES(?,?,?,?,?)";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productId); ps.setString(2, type);
            ps.setInt(3, qty); ps.setString(4, performedBy);
            ps.setString(5, note);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // GET ALL TRANSACTIONS
    public List<Map<String, String>> getAllTransactions() {
        List<Map<String, String>> list = new ArrayList<>();
        String sql = "SELECT t.id, p.name AS product_name, t.type, t.quantity, " +
                     "t.performed_by, t.note, t.created_at " +
                     "FROM transactions t LEFT JOIN products p ON t.product_id=p.id " +
                     "ORDER BY t.id DESC LIMIT 100";
        try (Connection c = getConn();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, String> row = new LinkedHashMap<>();
                row.put("id",           String.valueOf(rs.getInt("id")));
                row.put("product_name", rs.getString("product_name"));
                row.put("type",         rs.getString("type"));
                row.put("quantity",     String.valueOf(rs.getInt("quantity")));
                row.put("performed_by", rs.getString("performed_by"));
                row.put("note",         rs.getString("note") != null ? rs.getString("note") : "");
                row.put("created_at",   rs.getString("created_at") != null ? rs.getString("created_at") : "");
                list.add(row);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // GET ALL AUDIT LOGS
    public List<Map<String, String>> getAllAuditLogs() {
        List<Map<String, String>> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs ORDER BY id DESC LIMIT 100";
        try (Connection c = getConn();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, String> row = new LinkedHashMap<>();
                row.put("id",          String.valueOf(rs.getInt("id")));
                row.put("username",    rs.getString("username"));
                row.put("action",      rs.getString("action"));
                row.put("description", rs.getString("description"));
                row.put("timestamp",   rs.getString("timestamp") != null ? rs.getString("timestamp") : "");
                list.add(row);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // LOG AUDIT
    public void logAudit(String username, String action, String description) {
        String sql = "INSERT INTO audit_logs(username,action,description) VALUES(?,?,?)";
        try (Connection c = getConn(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username); ps.setString(2, action);
            ps.setString(3, description);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("id"), rs.getString("name"), rs.getString("category"),
            rs.getInt("quantity"), rs.getDouble("price"), rs.getInt("reorder_level")
        );
    }
}