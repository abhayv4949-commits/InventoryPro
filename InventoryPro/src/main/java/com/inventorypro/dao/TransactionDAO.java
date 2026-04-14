package com.inventorypro.dao;

import com.inventorypro.DBConnection;
import com.inventorypro.model.Transaction;
import javafx.collections.*;
import java.sql.*;

public class TransactionDAO {

    public ObservableList<Transaction> getAll() {
        ObservableList<Transaction> list = FXCollections.observableArrayList();
        String sql = "SELECT t.*, p.name FROM transactions t " +
                     "LEFT JOIN products p ON t.product_id=p.id ORDER BY t.id DESC";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next())
                list.add(new Transaction(
                    rs.getInt("id"), rs.getInt("product_id"),
                    rs.getString("name"), rs.getString("type"),
                    rs.getInt("quantity"),
                    rs.getString("created_at") != null ? rs.getString("created_at") : "",
                    rs.getString("note") != null ? rs.getString("note") : ""
                ));
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public boolean add(int productId, String type, int qty, String note) {
        String sql = "INSERT INTO transactions(product_id,type,quantity,note) VALUES(?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productId); ps.setString(2, type);
            ps.setInt(3, qty);       ps.setString(4, note);
            return ps.executeUpdate() > 0;
        } catch (Exception e) { e.printStackTrace(); return false; }
    }
}